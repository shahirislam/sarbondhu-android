package com.sarbondhu.app.ui.admin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.sarbondhu.app.R;

import org.junit.Test;

public class ActivityTextTest {

    private static final String[] ACTIONS = {"fertilizer_created", "fertilizer_updated",
            "fertilizer_deactivated", "dealer_created", "dealer_updated", "dealer_activated",
            "dealer_deactivated", "dealer_password_reset", "dealer_password_changed",
            "stock_set", "stock_adjusted", "sale_created"};

    @Test
    public void everyBackendActionHasBanglaText() {
        for (String action : ACTIONS) {
            assertNotEquals(action, 0, ActivityText.templateFor(action));
        }
    }

    @Test
    public void saleUsesSaleTemplate() {
        assertEquals(R.string.activity_sale_created, ActivityText.templateFor("sale_created"));
    }

    @Test
    public void unknownActionHasNoTemplate() {
        assertEquals(0, ActivityText.templateFor("something_new"));
        assertEquals(0, ActivityText.templateFor(null));
    }
}
