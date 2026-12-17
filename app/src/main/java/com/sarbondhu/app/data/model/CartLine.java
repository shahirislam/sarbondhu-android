package com.sarbondhu.app.data.model;

/** A fertilizer and quantity the dealer wants to sell. */
public class CartLine {

    private final String fertilizerId;
    private final double quantity;

    public CartLine(String fertilizerId, double quantity) {
        this.fertilizerId = fertilizerId;
        this.quantity = quantity;
    }

    public String getFertilizerId() {
        return fertilizerId;
    }

    public double getQuantity() {
        return quantity;
    }
}
