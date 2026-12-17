package com.sarbondhu.app.data.model;

/** A fertilizer shop. Each shop is also a dealer account that logs in with its phone. */
public class Shop {

    /** Photo address from the server ("/uploads/..." or absolute), or null. */
    private String photoUrl;
    private String id;
    private String shopName;
    private String ownerName;
    private String phone;
    private String district;
    private String upazila;
    private String address;
    private String licenseNumber;
    private Boolean active;

    public Shop() {
    }

    public Shop(String id, String shopName, String ownerName, String phone,
                String district, String upazila, String address) {
        this(id, shopName, ownerName, phone, district, upazila, address, null, true);
    }

    public Shop(String id, String shopName, String ownerName, String phone, String district,
                String upazila, String address, String licenseNumber, boolean active) {
        this.id = id;
        this.shopName = shopName;
        this.ownerName = ownerName;
        this.phone = phone;
        this.district = district;
        this.upazila = upazila;
        this.address = address;
        this.licenseNumber = licenseNumber;
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public String getShopName() {
        return orEmpty(shopName);
    }

    public String getOwnerName() {
        return orEmpty(ownerName);
    }

    public String getPhone() {
        return orEmpty(phone);
    }

    public String getDistrict() {
        return orEmpty(district);
    }

    public String getUpazila() {
        return orEmpty(upazila);
    }

    public String getAddress() {
        return orEmpty(address);
    }

    /** Address, upazila and district joined with commas, skipping empty parts. */
    public String getLocationLine() {
        StringBuilder line = new StringBuilder();
        for (String part : new String[] {getAddress(), getUpazila(), getDistrict()}) {
            if (!part.trim().isEmpty()) {
                if (line.length() > 0) {
                    line.append(", ");
                }
                line.append(part.trim());
            }
        }
        return line.toString();
    }

    public String getLicenseNumber() {
        return orEmpty(licenseNumber);
    }

    /** Missing in JSON means active. */
    public boolean isActive() {
        return active == null || active;
    }

    public String getPhotoUrl() {
        return photoUrl == null || photoUrl.isEmpty() ? null : photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}
