package com.sarbondhu.app.util;

import java.net.URI;

/** Turns a photo address from the server into a full URL the app can load. */
public final class ImageUrls {

    private ImageUrls() {
    }

    /**
     * @param apiBaseUrl e.g. https://host/api/v1/
     * @param url        "/uploads/..." from our server, or an already absolute URL
     * @return the full URL, or null when there is no photo
     */
    public static String resolve(String apiBaseUrl, String url) {
        if (url == null || url.trim().isEmpty()) {
            return null;
        }
        String trimmed = url.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        URI base = URI.create(apiBaseUrl);
        return base.getScheme() + "://" + base.getRawAuthority()
                + (trimmed.startsWith("/") ? trimmed : "/" + trimmed);
    }
}
