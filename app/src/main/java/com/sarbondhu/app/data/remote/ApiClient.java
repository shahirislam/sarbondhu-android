package com.sarbondhu.app.data.remote;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.sarbondhu.app.BuildConfig;
import com.sarbondhu.app.session.Session;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Blocking JSON client for the SarBondhu API. Call it off the main thread.
 * Returns the {@code data} part of the server's {@code {success, message, data}} envelope.
 */
public class ApiClient {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final MediaType JPEG = MediaType.get("image/jpeg");
    private static volatile ApiClient instance;

    private final String baseUrl;
    private final OkHttpClient http;
    private final Gson gson = new Gson();

    public ApiClient(String baseUrl, OkHttpClient http) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        this.http = http;
    }

    public static ApiClient get() {
        if (instance == null) {
            synchronized (ApiClient.class) {
                if (instance == null) {
                    OkHttpClient http = new OkHttpClient.Builder()
                            .connectTimeout(15, TimeUnit.SECONDS)
                            .readTimeout(15, TimeUnit.SECONDS)
                            .writeTimeout(15, TimeUnit.SECONDS)
                            .build();
                    instance = new ApiClient(BuildConfig.API_BASE_URL, http);
                }
            }
        }
        return instance;
    }

    public JsonElement get(String path) throws IOException {
        return send(path, "GET", null);
    }

    public JsonElement post(String path, Object body) throws IOException {
        return send(path, "POST", body);
    }

    public JsonElement put(String path, Object body) throws IOException {
        return send(path, "PUT", body);
    }

    public JsonElement patch(String path, Object body) throws IOException {
        return send(path, "PATCH", body);
    }

    public JsonElement delete(String path) throws IOException {
        return send(path, "DELETE", null);
    }

    /** Sends a JPEG photo as a multipart form upload (file name photo.jpg) under the given field. */
    public JsonElement upload(String path, String field, byte[] jpeg) throws IOException {
        RequestBody body = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(field, "photo.jpg", RequestBody.create(jpeg, JPEG))
                .build();
        // A photo on a slow connection can take longer than a normal request.
        OkHttpClient slow = http.newBuilder().writeTimeout(60, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS).build();
        return execute(slow, path, "POST", body);
    }

    private JsonElement send(String path, String method, Object body) throws IOException {
        RequestBody requestBody = null;
        if (body != null) {
            String json = body instanceof JsonElement ? body.toString() : gson.toJson(body);
            requestBody = RequestBody.create(json, JSON);
        } else if (!"GET".equals(method) && !"DELETE".equals(method)) {
            requestBody = RequestBody.create("{}", JSON);
        }
        return execute(http, path, method, requestBody);
    }

    private JsonElement execute(OkHttpClient client, String path, String method, RequestBody requestBody)
            throws IOException {

        Request.Builder builder = new Request.Builder()
                .url(baseUrl + (path.startsWith("/") ? path.substring(1) : path))
                .method(method, requestBody)
                .header("Accept", "application/json");
        String token = Session.get().getToken();
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        try (Response response = client.newCall(builder.build()).execute()) {
            ResponseBody responseBody = response.body();
            String text = responseBody == null ? "" : responseBody.string();
            JsonObject envelope = parse(text);

            if (!response.isSuccessful()) {
                throw new ApiException(response.code(), message(envelope, response), fieldErrors(envelope));
            }
            if (envelope == null) {
                throw new ApiException(response.code(), "Unreadable response", null);
            }
            JsonElement data = envelope.get("data");
            return data == null ? JsonNull.INSTANCE : data;
        }
    }

    private static JsonObject parse(String text) {
        try {
            JsonElement element = JsonParser.parseString(text);
            return element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (JsonParseException | IllegalStateException e) {
            return null;
        }
    }

    private static String message(JsonObject envelope, Response response) {
        if (envelope != null && envelope.has("message") && envelope.get("message").isJsonPrimitive()) {
            return envelope.get("message").getAsString();
        }
        return response.message();
    }

    private static List<String> fieldErrors(JsonObject envelope) {
        List<String> fields = new ArrayList<>();
        if (envelope == null || !envelope.has("errors") || !envelope.get("errors").isJsonArray()) {
            return fields;
        }
        for (JsonElement error : envelope.getAsJsonArray("errors")) {
            if (error.isJsonObject() && error.getAsJsonObject().has("field")) {
                fields.add(error.getAsJsonObject().get("field").getAsString());
            }
        }
        return fields;
    }
}
