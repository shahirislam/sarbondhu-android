package com.sarbondhu.app.data.remote;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/** The server answered with an error status. Network failures are plain IOExceptions. */
public class ApiException extends IOException {

    private final int status;
    private final String serverMessage;
    private final List<String> fieldErrors;

    public ApiException(int status, String serverMessage, List<String> fieldErrors) {
        super("HTTP " + status + ": " + serverMessage);
        this.status = status;
        this.serverMessage = serverMessage == null ? "" : serverMessage;
        this.fieldErrors = fieldErrors == null ? Collections.emptyList() : fieldErrors;
    }

    public int getStatus() {
        return status;
    }

    public String getServerMessage() {
        return serverMessage;
    }

    /** The {@code field} names from the server's errors list. */
    public List<String> getFieldErrors() {
        return fieldErrors;
    }

    public boolean isUnauthorized() {
        return status == 401;
    }
}
