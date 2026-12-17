package com.sarbondhu.app.data.repository;

import com.sarbondhu.app.data.remote.ApiException;

import java.util.List;
import java.util.Locale;

/** A business rule refused a change. The UI maps the reason to a Bangla message. */
public class DataException extends Exception {

    public enum Reason { NOT_FOUND, USERNAME_TAKEN, NEGATIVE_STOCK, INVALID_AMOUNT,
        INSUFFICIENT_STOCK, EMPTY_CART, DEALER_INACTIVE, WRONG_PASSWORD,
        NETWORK, PHONE_TAKEN, LICENSE_TAKEN, SESSION_EXPIRED }

    private final Reason reason;

    public DataException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public DataException(Reason reason, Throwable cause) {
        super(reason.name(), cause);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }

    /** Turns a server error into the matching business-rule reason. */
    public static DataException from(ApiException e) {
        return new DataException(reasonFor(e), e);
    }

    private static Reason reasonFor(ApiException e) {
        String message = e.getServerMessage().toLowerCase(Locale.ROOT);
        List<String> fields = e.getFieldErrors();
        switch (e.getStatus()) {
            case 401:
                return Reason.SESSION_EXPIRED;
            case 403:
                return message.contains("deactivated") || message.contains("approved")
                        ? Reason.DEALER_INACTIVE : Reason.SESSION_EXPIRED;
            case 404:
                return Reason.NOT_FOUND;
            case 409:
                if (fields.contains("phone")) {
                    return Reason.PHONE_TAKEN;
                }
                if (fields.contains("licenseNumber")) {
                    return Reason.LICENSE_TAKEN;
                }
                return Reason.INVALID_AMOUNT;
            default:
                if (message.contains("insufficient")) {
                    return Reason.INSUFFICIENT_STOCK;
                }
                if (message.contains("below zero")) {
                    return Reason.NEGATIVE_STOCK;
                }
                if (fields.contains("currentPassword")) {
                    return Reason.WRONG_PASSWORD;
                }
                return Reason.INVALID_AMOUNT;
        }
    }
}
