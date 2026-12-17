package com.sarbondhu.app.data.model;

import java.util.Collections;
import java.util.List;

public class Fertilizer {

    /** Photo address from the server ("/uploads/..." or absolute), or null. */
    private String imageUrl;
    private String id;
    private String name;
    private String category;
    private String npkRatio;
    private String description;
    private String usage;
    private List<String> recommendedCrops;
    private double unitPrice;
    private String unit;
    private String type;

    public Fertilizer() {
    }

    public Fertilizer(String id, String name, String category, String npkRatio, String description,
                      String usage, List<String> recommendedCrops, double unitPrice, String unit) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.npkRatio = npkRatio;
        this.description = description;
        this.usage = usage;
        this.recommendedCrops = recommendedCrops;
        this.unitPrice = unitPrice;
        this.unit = unit;
    }

    public Fertilizer(String id, String name, String type, String category, String npkRatio,
                      String description, String usage, List<String> recommendedCrops,
                      double unitPrice, String unit) {
        this(id, name, category, npkRatio, description, usage, recommendedCrops, unitPrice, unit);
        this.type = type;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return orEmpty(name);
    }

    /** Backend type code: Urea, TSP, MOP, DAP, NPK, Gypsum, Zinc or Other. Empty when unknown. */
    public String getType() {
        return orEmpty(type);
    }

    public String getCategory() {
        return orEmpty(category);
    }

    public String getNpkRatio() {
        return orEmpty(npkRatio);
    }

    public String getDescription() {
        return orEmpty(description);
    }

    public String getUsage() {
        return orEmpty(usage);
    }

    public List<String> getRecommendedCrops() {
        return recommendedCrops == null ? Collections.emptyList() : recommendedCrops;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public String getUnit() {
        return orEmpty(unit);
    }

    public Fertilizer withId(String newId) {
        return new Fertilizer(newId, name, type, category, npkRatio, description, usage,
                recommendedCrops, unitPrice, unit);
    }

    public String getImageUrl() {
        return imageUrl == null || imageUrl.isEmpty() ? null : imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}
