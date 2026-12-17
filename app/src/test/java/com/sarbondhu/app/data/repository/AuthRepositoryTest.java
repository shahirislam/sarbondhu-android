package com.sarbondhu.app.data.repository;

import static org.junit.Assert.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.Fixtures;
import com.sarbondhu.app.data.repository.AuthRepository.LoginOutcome;
import com.sarbondhu.app.data.repository.AuthRepository.LoginResult;
import com.sarbondhu.app.data.repository.AuthRepository.Role;

import java.io.IOException;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class AuthRepositoryTest {

    private static final String DEALER_LOGIN = Fixtures.ok("{\"token\":\"jwt-dealer\","
            + "\"user\":{\"_id\":\"u1\",\"name\":\"Karim\",\"phone\":\"01810000001\",\"role\":\"dealer\"},"
            + "\"dealer\":{\"_id\":\"d1\",\"shopName\":\"Mock Agro Store\"}}");
    private static final String ADMIN_LOGIN = Fixtures.ok("{\"token\":\"jwt-admin\","
            + "\"user\":{\"_id\":\"a1\",\"name\":\"SarBondhu Admin\",\"phone\":\"01700000000\",\"role\":\"admin\"},"
            + "\"dealer\":null}");

    private MockWebServer server;
    private AuthRepository repository;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        repository = new AuthRepository(new ApiClient(server.url("/api/v1/").toString(), new OkHttpClient()));
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    private void enqueue(int code, String body) {
        server.enqueue(new MockResponse().setResponseCode(code).setBody(body));
    }

    @Test
    public void dealerLogsInWithShopIdNameAndToken() throws Exception {
        enqueue(200, DEALER_LOGIN);

        LoginOutcome outcome = repository.login(Role.DEALER, "01810000001", "Dealer@123");

        assertEquals(LoginResult.SUCCESS, outcome.getResult());
        assertEquals("d1", outcome.getUserId());
        assertEquals("Mock Agro Store", outcome.getDisplayName());
        assertEquals("jwt-dealer", outcome.getToken());
        assertEquals("/api/v1/auth/login", server.takeRequest().getPath());
    }

    @Test
    public void adminLogsInWithUserIdAndName() throws Exception {
        enqueue(200, ADMIN_LOGIN);

        LoginOutcome outcome = repository.login(Role.ADMIN, "01700000000", "secret123");

        assertEquals(LoginResult.SUCCESS, outcome.getResult());
        assertEquals("a1", outcome.getUserId());
        assertEquals("SarBondhu Admin", outcome.getDisplayName());
    }

    @Test
    public void banglaDigitsAreSentAsAscii() throws Exception {
        enqueue(200, DEALER_LOGIN);

        repository.login(Role.DEALER, "০১৮১০০০০০০১", "Dealer@123");

        JsonObject body = JsonParser.parseString(server.takeRequest().getBody().readUtf8()).getAsJsonObject();
        assertEquals("01810000001", body.get("phone").getAsString());
        assertEquals("Dealer@123", body.get("password").getAsString());
    }

    @Test
    public void roleMustMatchAccount() throws Exception {
        enqueue(200, DEALER_LOGIN);

        LoginOutcome outcome = repository.login(Role.ADMIN, "01810000001", "Dealer@123");

        assertEquals(LoginResult.WRONG_CREDENTIALS, outcome.getResult());
    }

    @Test
    public void wrongPasswordIsRejected() throws Exception {
        enqueue(401, "{\"success\":false,\"message\":\"Invalid credentials\",\"errors\":[]}");

        assertEquals(LoginResult.WRONG_CREDENTIALS,
                repository.login(Role.DEALER, "01810000001", "nope").getResult());
    }

    @Test
    public void malformedPhoneIsRejectedAsWrongCredentials() throws Exception {
        enqueue(400, "{\"success\":false,\"message\":\"Validation failed\","
                + "\"errors\":[{\"field\":\"phone\",\"message\":\"Phone number must be 10-15 digits\"}]}");

        assertEquals(LoginResult.WRONG_CREDENTIALS,
                repository.login(Role.DEALER, "123", "whatever").getResult());
    }

    @Test
    public void deactivatedAccountIsInactive() throws Exception {
        enqueue(403, "{\"success\":false,\"message\":\"Account is deactivated\",\"errors\":[]}");

        assertEquals(LoginResult.INACTIVE,
                repository.login(Role.DEALER, "01810000001", "Dealer@123").getResult());
    }
}
