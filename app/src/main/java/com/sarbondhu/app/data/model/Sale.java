package com.sarbondhu.app.data.model;

import java.util.Collections;
import java.util.List;

/** One invoice: who bought, when, and the fertilizers on it. */
public class Sale {

    private final String id;
    private final String invoiceNo;
    private final String shopId;
    private final String customerName;
    private final String customerPhone;
    private final long timestamp;
    private final List<SaleItem> items;

    private Sale(String id, String invoiceNo, String shopId, String customerName, String customerPhone,
                 long timestamp, List<SaleItem> items) {
        this.id = id;
        this.invoiceNo = invoiceNo;
        this.shopId = shopId;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.timestamp = timestamp;
        this.items = items;
    }

    public static Sale made(String id, String invoiceNo, String shopId, String customerName,
                            String customerPhone, long timestamp, List<SaleItem> items) {
        return new Sale(id, invoiceNo, shopId, customerName, customerPhone, timestamp, items);
    }

    public String getId() {
        return id;
    }

    public String getInvoiceNo() {
        return invoiceNo == null ? "" : invoiceNo;
    }

    public String getShopId() {
        return shopId;
    }

    public String getCustomerName() {
        return customerName == null ? "" : customerName;
    }

    public String getCustomerPhone() {
        return customerPhone == null ? "" : customerPhone;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public List<SaleItem> getItems() {
        return items == null ? Collections.emptyList() : items;
    }

    public double getTotal() {
        double total = 0;
        for (SaleItem item : getItems()) {
            total += item.getLineTotal();
        }
        return total;
    }
}
