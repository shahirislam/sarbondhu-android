package com.sarbondhu.app.data.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ShopTest {

    @Test
    public void locationLineSkipsEmptyParts() {
        assertEquals("Mirpur 10, Dhaka", new Shop("1", "s", "o", "p", "", "", "Mirpur 10, Dhaka").getLocationLine());
        assertEquals("বাসস্ট্যান্ড, শেরপুর, বগুড়া",
                new Shop("1", "s", "o", "p", "বগুড়া", "শেরপুর", "বাসস্ট্যান্ড").getLocationLine());
        assertEquals("বগুড়া", new Shop("1", "s", "o", "p", "বগুড়া", "", "").getLocationLine());
    }
}
