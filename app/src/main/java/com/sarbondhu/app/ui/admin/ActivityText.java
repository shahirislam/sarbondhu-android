package com.sarbondhu.app.ui.admin;

import android.content.Context;

import androidx.annotation.StringRes;

import com.sarbondhu.app.R;

/** Turns a server activity code ({@code sale_created}, …) into a Bangla sentence. */
public final class ActivityText {

    private ActivityText() {
    }

    /** A sentence about {@code targetName}; an unknown code shows just the name. */
    public static String format(Context context, String action, String targetName) {
        int template = templateFor(action);
        return template == 0 ? targetName : context.getString(template, targetName);
    }

    /** The string template for a code, or 0 when the app does not know it. */
    @StringRes
    static int templateFor(String action) {
        if (action == null) {
            return 0;
        }
        switch (action) {
            case "fertilizer_created":
                return R.string.activity_fertilizer_created;
            case "fertilizer_updated":
                return R.string.activity_fertilizer_updated;
            case "fertilizer_deactivated":
                return R.string.activity_fertilizer_deactivated;
            case "dealer_created":
                return R.string.activity_dealer_created;
            case "dealer_updated":
                return R.string.activity_dealer_updated;
            case "dealer_activated":
                return R.string.activity_dealer_activated;
            case "dealer_deactivated":
                return R.string.activity_dealer_deactivated;
            case "dealer_password_reset":
                return R.string.activity_dealer_password_reset;
            case "dealer_password_changed":
                return R.string.activity_dealer_password_changed;
            case "stock_set":
                return R.string.activity_stock_set;
            case "stock_adjusted":
                return R.string.activity_stock_adjusted;
            case "sale_created":
                return R.string.activity_sale_created;
            default:
                return 0;
        }
    }
}
