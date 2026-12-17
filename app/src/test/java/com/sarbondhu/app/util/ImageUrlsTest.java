package com.sarbondhu.app.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ImageUrlsTest {

    private static final String BASE = "https://h.example/api/v1/";

    @Test
    public void serverPathIsResolvedAgainstTheApiHost() {
        assertEquals("https://h.example/uploads/a.jpg", ImageUrls.resolve(BASE, "/uploads/a.jpg"));
    }

    @Test
    public void absoluteUrlIsKept() {
        assertEquals("https://res.cloudinary.com/x.jpg",
                ImageUrls.resolve(BASE, "https://res.cloudinary.com/x.jpg"));
    }

    @Test
    public void emptyMeansNoPhoto() {
        assertNull(ImageUrls.resolve(BASE, null));
        assertNull(ImageUrls.resolve(BASE, ""));
        assertNull(ImageUrls.resolve(BASE, "   "));
    }

    @Test
    public void portIsKept() {
        assertEquals("http://10.0.2.2:5050/uploads/b.png",
                ImageUrls.resolve("http://10.0.2.2:5050/api/v1/", "/uploads/b.png"));
    }
}
