package com.sarbondhu.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sarbondhu.app.data.repository.AuthRepository.Role;
import com.sarbondhu.app.session.Session;

import java.io.IOException;
import java.util.Collections;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ApiClientTest {

    private MockWebServer server;
    private ApiClient client;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        client = new ApiClient(server.url("/api/v1/").toString(), new OkHttpClient());
    }

    @After
    public void tearDown() throws IOException {
        Session.get().logout();
        server.shutdown();
    }

    private static MockResponse json(int code, String body) {
        return new MockResponse().setResponseCode(code)
                .setHeader("Content-Type", "application/json").setBody(body);
    }

    @Test
    public void getUnwrapsData() throws Exception {
        server.enqueue(json(200, "{\"success\":true,\"message\":\"ok\",\"data\":{\"x\":5}}"));

        JsonElement data = client.get("farmer/fertilizers");

        assertEquals(5, data.getAsJsonObject().get("x").getAsInt());
        assertEquals("/api/v1/farmer/fertilizers", server.takeRequest().getPath());
    }

    @Test
    public void sendsBearerTokenWhenLoggedIn() throws Exception {
        Session.get().login(Role.DEALER, "1", "দোকান", "abc.def");
        server.enqueue(json(200, "{\"success\":true,\"data\":{}}"));

        client.get("dealer/dashboard");

        assertEquals("Bearer abc.def", server.takeRequest().getHeader("Authorization"));
    }

    @Test
    public void noAuthorizationHeaderWhenLoggedOut() throws Exception {
        server.enqueue(json(200, "{\"success\":true,\"data\":{}}"));

        client.get("farmer/fertilizers");

        assertNull(server.takeRequest().getHeader("Authorization"));
    }

    @Test
    public void postSendsJsonBody() throws Exception {
        server.enqueue(json(201, "{\"success\":true,\"data\":{}}"));
        JsonObject body = new JsonObject();
        body.addProperty("phone", "01810000001");

        client.post("auth/login", body);

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("{\"phone\":\"01810000001\"}", request.getBody().readUtf8());
    }

    @Test
    public void badRequestThrowsWithFieldErrors() throws Exception {
        server.enqueue(json(400, "{\"success\":false,\"message\":\"Validation failed\","
                + "\"errors\":[{\"field\":\"currentPassword\",\"message\":\"wrong\"}]}"));
        try {
            client.patch("auth/password", new JsonObject());
            fail("expected ApiException");
        } catch (ApiException e) {
            assertEquals(400, e.getStatus());
            assertEquals("Validation failed", e.getServerMessage());
            assertEquals(Collections.singletonList("currentPassword"), e.getFieldErrors());
            assertFalse(e.isUnauthorized());
        }
    }

    @Test
    public void unauthorizedIsFlagged() throws Exception {
        server.enqueue(json(401, "{\"success\":false,\"message\":\"Invalid or expired token\",\"errors\":[]}"));
        try {
            client.get("dealer/dashboard");
            fail("expected ApiException");
        } catch (ApiException e) {
            assertTrue(e.isUnauthorized());
        }
    }

    @Test
    public void nonJsonErrorStillThrowsApiException() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(502).setBody("<html>bad gateway</html>"));
        try {
            client.get("farmer/fertilizers");
            fail("expected ApiException");
        } catch (ApiException e) {
            assertEquals(502, e.getStatus());
        }
    }

    @Test
    public void serverDownThrowsIOException() throws Exception {
        server.shutdown();
        try {
            client.get("farmer/fertilizers");
            fail("expected IOException");
        } catch (ApiException e) {
            fail("network failure must not look like a server answer");
        } catch (IOException expected) {
            // ok
        }
    }
}
