package com.sarbondhu.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sarbondhu.app.data.model.Fertilizer;
import com.sarbondhu.app.data.model.Shop;

import java.util.Arrays;

import org.junit.Test;

public class RemoteMapperTest {

    private static JsonObject obj(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    @Test
    public void clusterFertilizerWithoutBanglaFieldsMapsSafely() {
        Fertilizer f = RemoteMapper.fertilizer(obj(Fixtures.CLUSTER_UREA));

        assertEquals("f1", f.getId());
        assertEquals("Mock Urea", f.getName());
        assertEquals("Urea", f.getType());
        assertEquals("", f.getCategory());
        assertEquals("", f.getUsage());
        assertTrue(f.getRecommendedCrops().isEmpty());
        assertEquals("46-0-0", f.getNpkRatio());
        assertEquals(27.0, f.getUnitPrice(), 0.0);
        assertEquals("কেজি", f.getUnit());
    }

    @Test
    public void banglaFieldsAreKept() {
        Fertilizer f = RemoteMapper.fertilizer(obj(Fixtures.BANGLA_TSP));

        assertEquals("ফসফরাস জাতীয় সার", f.getCategory());
        assertEquals("০-৪৬-০", f.getNpkRatio());
        assertEquals("জমি তৈরির সময়", f.getUsage());
        assertEquals(Arrays.asList("ধান", "গম"), f.getRecommendedCrops());
        assertEquals("বস্তা", f.getUnit());
    }

    @Test
    public void npkIsEmptyWhenNoComposition() {
        Fertilizer f = RemoteMapper.fertilizer(obj("{\"_id\":\"x\",\"name\":\"X\",\"pricePerUnit\":1}"));
        assertEquals("", f.getNpkRatio());
        assertEquals("", f.getUnit());
    }

    @Test
    public void unitCodesRoundTrip() {
        assertEquals("kg", RemoteMapper.unitCode("কেজি"));
        assertEquals("bag", RemoteMapper.unitCode("বস্তা"));
        assertEquals("ton", RemoteMapper.unitCode("টন"));
        assertEquals("kg", RemoteMapper.unitCode(""));
    }

    @Test
    public void dealerMapsToShopPreferringShopPhone() {
        Shop shop = RemoteMapper.shop(obj(Fixtures.DEALER_ROW).getAsJsonObject("dealer"));

        assertEquals("d1", shop.getId());
        assertEquals("Mock Agro Store", shop.getShopName());
        assertEquals("Karim", shop.getOwnerName());
        assertEquals("01810000001", shop.getPhone());
        assertEquals("ঢাকা", shop.getDistrict());
        assertEquals("মিরপুর", shop.getUpazila());
        assertEquals("Mirpur 10", shop.getAddress());
        assertTrue(shop.isActive());
    }

    @Test
    public void dealerWithoutShopPhoneUsesAccountPhone() {
        Shop shop = RemoteMapper.shop(obj("{\"_id\":\"d2\",\"shopName\":\"S\",\"user\":{\"name\":\"N\","
                + "\"phone\":\"01700000000\",\"isActive\":false}}"));
        assertEquals("01700000000", shop.getPhone());
        assertEquals(false, shop.isActive());
    }

    @Test
    public void invoiceMapsToSaleWithItemsAndTimestamp() {
        com.sarbondhu.app.data.model.Sale sale = RemoteMapper.invoice(obj(Fixtures.INVOICE));

        assertEquals("SB-0001", sale.getInvoiceNo());
        assertEquals("করিম", sale.getCustomerName());
        assertEquals("", sale.getCustomerPhone());
        assertEquals(1797568200000L, sale.getTimestamp());
        assertEquals(2, sale.getItems().size());
        assertEquals("Mock Urea", sale.getItems().get(0).getFertilizerName());
        assertEquals("কেজি", sale.getItems().get(0).getUnit());
        assertEquals(300.0, sale.getItems().get(0).getLineTotal(), 0.0);
        assertEquals(525.0, sale.getTotal(), 0.0);
    }

    @Test
    public void stockRowMapsQuantityPriceAndFlag() {
        com.sarbondhu.app.data.model.DealerStockRow row = RemoteMapper.stockRow(obj(Fixtures.STOCK_ROW));

        assertEquals("f1", row.getFertilizer().getId());
        assertEquals(90.0, row.getQuantity(), 0.0);
        assertEquals(30.0, row.getSellingPrice(), 0.0);
        assertTrue(row.hasStock());
    }

    @Test
    public void badTimestampBecomesZero() {
        assertEquals(0L, RemoteMapper.timestamp("not a date"));
        assertEquals(0L, RemoteMapper.timestamp(""));
    }

    @Test
    public void legacySaleWithoutNumberKeepsItsOwnId() {
        com.sarbondhu.app.data.model.Sale sale = RemoteMapper.invoice(obj("{\"id\":\"6b21a5\",\"invoiceNo\":null,"
                + "\"soldAt\":\"2026-12-12T04:30:00.000Z\",\"items\":[]}"));

        assertEquals("6b21a5", sale.getId());
        assertEquals("", sale.getInvoiceNo());
    }

    @Test
    public void fertilizerImageUrlIsRead() {
        Fertilizer f = RemoteMapper.fertilizer(obj(
                "{\"_id\":\"f9\",\"name\":\"X\",\"image\":{\"publicId\":\"p\",\"secureUrl\":\"/uploads/f.jpg\"}}"));
        assertEquals("/uploads/f.jpg", f.getImageUrl());
    }

    @Test
    public void missingOrNullImageMeansNoPhoto() {
        assertEquals(null, RemoteMapper.fertilizer(obj("{\"_id\":\"f9\",\"image\":null}")).getImageUrl());
        assertEquals(null, RemoteMapper.fertilizer(obj("{\"_id\":\"f9\"}")).getImageUrl());
    }

    @Test
    public void dealerPhotoUrlIsReadForShopsAndDealerAccounts() {
        String json = "{\"_id\":\"d1\",\"shopName\":\"S\",\"user\":{\"name\":\"N\",\"phone\":\"01810000001\"},"
                + "\"profilePicture\":{\"publicId\":\"p\",\"secureUrl\":\"/uploads/d.jpg\"}}";
        assertEquals("/uploads/d.jpg", RemoteMapper.shop(obj(json)).getPhotoUrl());
        assertEquals("/uploads/d.jpg", RemoteMapper.dealerAccount(obj(json)).getPhotoUrl());
        assertEquals(null, RemoteMapper.shop(obj("{\"_id\":\"d2\",\"profilePicture\":null}")).getPhotoUrl());
    }
}
