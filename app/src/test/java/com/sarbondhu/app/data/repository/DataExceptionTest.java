package com.sarbondhu.app.data.repository;

import static org.junit.Assert.assertEquals;

import com.sarbondhu.app.data.remote.ApiException;
import com.sarbondhu.app.data.repository.DataException.Reason;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

public class DataExceptionTest {

    private static Reason map(int status, String message, String... fields) {
        List<String> list = fields.length == 0 ? Collections.emptyList() : Arrays.asList(fields);
        return DataException.from(new ApiException(status, message, list)).getReason();
    }

    @Test
    public void mapsServerErrorsToReasons() {
        assertEquals(Reason.SESSION_EXPIRED, map(401, "Invalid or expired token"));
        assertEquals(Reason.PHONE_TAKEN, map(409, "An account with this phone already exists", "phone"));
        assertEquals(Reason.LICENSE_TAKEN, map(409, "A dealer with this license number already exists", "licenseNumber"));
        assertEquals(Reason.NOT_FOUND, map(404, "Dealer not found"));
        assertEquals(Reason.INSUFFICIENT_STOCK, map(400, "Insufficient available stock", "items[1].quantity"));
        assertEquals(Reason.NEGATIVE_STOCK, map(400, "Stock cannot go below zero", "delta"));
        assertEquals(Reason.WRONG_PASSWORD, map(400, "Current password is incorrect", "currentPassword"));
        assertEquals(Reason.DEALER_INACTIVE, map(403, "Account is deactivated"));
        assertEquals(Reason.INVALID_AMOUNT, map(400, "Validation failed", "quantity"));
    }
}
