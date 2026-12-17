package com.sarbondhu.app.data.model;

/** How much of one fertilizer one shop has. */
public class Stock {

    private String shopId;
    private String fertilizerId;
    private double quantity;
    private double sellingPrice;

    public Stock() {
    }

    public Stock(String shopId, String fertilizerId, double quantity, double sellingPrice) {
        this.shopId = shopId;
        this.fertilizerId = fertilizerId;
        this.quantity = quantity;
        this.sellingPrice = sellingPrice;
    }

    public String getShopId() {
        return shopId;
    }

    public String getFertilizerId() {
        return fertilizerId;
    }

    public double getQuantity() {
        return quantity;
    }

    public double getSellingPrice() {
        return sellingPrice;
    }
}
