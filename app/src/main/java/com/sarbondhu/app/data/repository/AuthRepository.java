package com.sarbondhu.app.data.repository;

import android.content.Context;

import com.google.gson.JsonObject;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.ApiException;
import com.sarbondhu.app.data.remote.RemoteMapper;
import com.sarbondhu.app.util.NumberInput;

import java.io.IOException;
import java.util.Locale;

/** Logs admins and dealers in through the API with their phone number and password. */
public class AuthRepository {

    public enum Role { ADMIN, DEALER }

    public enum LoginResult { SUCCESS, WRONG_CREDENTIALS, INACTIVE }

    public static final class LoginOutcome {
        private final LoginResult result;
        private final String userId;
        private final String displayName;
        private final String token;

        LoginOutcome(LoginResult result, String userId, String displayName, String token) {
            this.result = result;
            this.userId = userId;
            this.displayName = displayName;
            this.token = token;
        }

        static LoginOutcome failed(LoginResult result) {
            return new LoginOutcome(result, null, "", null);
        }

        public LoginResult getResult() {
            return result;
        }

        /** Dealer id for dealers, user id for admins. */
        public String getUserId() {
            return userId;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getToken() {
            return token;
        }
    }

    private static volatile AuthRepository instance;

    private final ApiClient api;

    public AuthRepository(ApiClient api) {
        this.api = api;
    }

    public static AuthRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (AuthRepository.class) {
                if (instance == null) {
                    instance = new AuthRepository(ApiClient.get());
                }
            }
        }
        return instance;
    }

    /** Network failures throw IOException; refused logins come back as an outcome. */
    public LoginOutcome login(Role role, String phone, String password) throws IOException {
        JsonObject body = new JsonObject();
        body.addProperty("phone", NumberInput.toAsciiDigits(phone));
        body.addProperty("password", password);

        JsonObject data;
        try {
            data = api.post("auth/login", body).getAsJsonObject();
        } catch (ApiException e) {
            if (e.getStatus() == 403) {
                return LoginOutcome.failed(LoginResult.INACTIVE);
            }
            if (e.getStatus() == 400 || e.getStatus() == 401 || e.getStatus() == 404) {
                return LoginOutcome.failed(LoginResult.WRONG_CREDENTIALS);
            }
            throw e;
        }

        JsonObject user = RemoteMapper.obj(data, "user");
        String expected = role == Role.ADMIN ? "admin" : "dealer";
        if (!expected.equals(RemoteMapper.str(user, "role"))) {
            return LoginOutcome.failed(LoginResult.WRONG_CREDENTIALS);
        }
        String token = RemoteMapper.str(data, "token");
        if (role == Role.DEALER) {
            JsonObject dealer = RemoteMapper.obj(data, "dealer");
            if (dealer == null) {
                return LoginOutcome.failed(LoginResult.WRONG_CREDENTIALS);
            }
            return new LoginOutcome(LoginResult.SUCCESS, RemoteMapper.str(dealer, "_id"),
                    RemoteMapper.str(dealer, "shopName"), token);
        }
        return new LoginOutcome(LoginResult.SUCCESS, RemoteMapper.str(user, "_id"),
                RemoteMapper.str(user, "name"), token);
    }

    static String normalise(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
