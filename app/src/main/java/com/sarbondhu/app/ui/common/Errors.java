package com.sarbondhu.app.ui.common;

import androidx.annotation.StringRes;

import com.sarbondhu.app.R;
import com.sarbondhu.app.data.repository.DataException;

/** Bangla message for each business-rule failure. */
public final class Errors {

    private Errors() {
    }

    @StringRes
    public static int messageFor(DataException.Reason reason) {
        switch (reason) {
            case NEGATIVE_STOCK:
                return R.string.error_negative_stock;
            case INVALID_AMOUNT:
                return R.string.error_invalid_number;
            case INSUFFICIENT_STOCK:
                return R.string.error_insufficient_stock;
            case EMPTY_CART:
                return R.string.error_empty_cart;
            case DEALER_INACTIVE:
                return R.string.error_dealer_inactive;
            case WRONG_PASSWORD:
                return R.string.error_wrong_current_password;
            case SERVER:
                return R.string.error_server;
            case INVALID_INPUT:
                return R.string.error_invalid_input;
            case INVALID_IMAGE:
                return R.string.error_invalid_image;
            case NETWORK:
                return R.string.error_network;
            case PHONE_TAKEN:
                return R.string.error_phone_taken;
            case LICENSE_TAKEN:
                return R.string.error_license_taken;
            case SESSION_EXPIRED:
                return R.string.error_session_expired;
            default:
                return R.string.error_not_found_item;
        }
    }
}
