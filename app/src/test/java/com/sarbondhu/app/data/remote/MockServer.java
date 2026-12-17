package com.sarbondhu.app.data.remote;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/** A fake backend for repository tests. */
public final class MockServer {

    public final MockWebServer server = new MockWebServer();

    public ApiClient start() throws IOException {
        server.start();
        return new ApiClient(server.url("/api/v1/").toString(), new OkHttpClient());
    }

    public void stop() throws IOException {
        server.shutdown();
    }

    public void ok(String dataJson) {
        server.enqueue(new MockResponse().setResponseCode(200).setBody(Fixtures.ok(dataJson)));
    }

    public void fail(int code, String message, String field) {
        String errors = field == null ? "[]"
                : "[{\"field\":\"" + field + "\",\"message\":\"" + message + "\"}]";
        server.enqueue(new MockResponse().setResponseCode(code)
                .setBody("{\"success\":false,\"message\":\"" + message + "\",\"errors\":" + errors + "}"));
    }

    public RecordedRequest take() throws InterruptedException {
        return server.takeRequest();
    }

    public static JsonObject body(RecordedRequest request) {
        return JsonParser.parseString(request.getBody().readUtf8()).getAsJsonObject();
    }
}
