package com.sarbondhu.app.data.remote;

/** Server responses shaped like the real cluster data. */
public final class Fixtures {

    private Fixtures() {
    }

    /** A fertilizer as the cluster has it today: no Bangla fields. */
    public static final String CLUSTER_UREA = "{\"_id\":\"f1\",\"name\":\"Mock Urea\",\"brand\":\"Mock\","
            + "\"type\":\"Urea\",\"description\":\"Nitrogen fertilizer\","
            + "\"nutrientComposition\":{\"nitrogen\":46,\"phosphorus\":0,\"potassium\":0,\"sulfur\":0,\"zinc\":0},"
            + "\"unit\":\"kg\",\"pricePerUnit\":27,\"image\":null,\"isActive\":true,\"dealerCount\":3}";

    public static final String BANGLA_TSP = "{\"_id\":\"f2\",\"name\":\"টিএসপি\",\"type\":\"TSP\","
            + "\"category\":\"ফসফরাস জাতীয় সার\",\"npkRatio\":\"০-৪৬-০\",\"usage\":\"জমি তৈরির সময়\","
            + "\"recommendedCrops\":[\"ধান\",\"গম\"],\"unit\":\"bag\",\"pricePerUnit\":1500,\"dealerCount\":0}";

    public static final String DEALER_ROW = "{\"dealer\":{\"_id\":\"d1\",\"shopName\":\"Mock Agro Store\","
            + "\"shopAddress\":\"Mirpur 10\",\"district\":\"ঢাকা\",\"upazila\":\"মিরপুর\",\"contactPhone\":\"01810000001\","
            + "\"user\":{\"_id\":\"u1\",\"name\":\"Karim\",\"phone\":\"01810000009\"}},"
            + "\"availableQuantity\":120,\"pricePerUnit\":27,\"sellingPrice\":30,\"unit\":\"kg\",\"distanceKm\":null}";

    public static String ok(String data) {
        return "{\"success\":true,\"message\":\"ok\",\"data\":" + data + "}";
    }
}
