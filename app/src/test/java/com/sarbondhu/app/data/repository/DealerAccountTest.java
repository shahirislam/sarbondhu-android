package com.sarbondhu.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sarbondhu.app.data.model.Shop;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.Fixtures;

import java.io.IOException;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** The logged-in dealer's own profile and password. */
public class DealerAccountTest {

    private MockWebServer server;
    private DealerRepository repository;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        repository = new DealerRepository(new ApiClient(server.url("/api/v1/").toString(), new OkHttpClient()));
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    public void ownProfileComesFromDealerProfile() throws Exception {
        server.enqueue(new MockResponse().setBody(Fixtures.ok("{\"dealer\":"
                + "{\"_id\":\"d1\",\"shopName\":\"Mock Agro\",\"shopAddress\":\"Mirpur\",\"licenseNumber\":\"LIC-1\","
                + "\"user\":{\"name\":\"Karim\",\"phone\":\"01810000001\",\"isActive\":true}}}")));

        Shop shop = repository.getOwnProfile();

        assertEquals("Mock Agro", shop.getShopName());
        assertEquals("01810000001", shop.getPhone());
        assertEquals("/api/v1/dealer/profile", server.takeRequest().getPath());
    }

    @Test
    public void changePasswordSendsCurrentAndNew() throws Exception {
        server.enqueue(new MockResponse().setBody(Fixtures.ok("{}")));

        repository.changePassword("Dealer@123", "newpass123");

        RecordedRequest request = server.takeRequest();
        assertEquals("PATCH", request.getMethod());
        assertEquals("/api/v1/auth/password", request.getPath());
        JsonObject body = JsonParser.parseString(request.getBody().readUtf8()).getAsJsonObject();
        assertEquals("Dealer@123", body.get("currentPassword").getAsString());
        assertEquals("newpass123", body.get("newPassword").getAsString());
    }

    @Test
    public void wrongCurrentPasswordIsReported() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(400).setBody("{\"success\":false,"
                + "\"message\":\"Current password is incorrect\","
                + "\"errors\":[{\"field\":\"currentPassword\",\"message\":\"Current password is incorrect\"}]}"));
        try {
            repository.changePassword("nope", "newpass123");
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.WRONG_PASSWORD, e.getReason());
        }
    }
}
