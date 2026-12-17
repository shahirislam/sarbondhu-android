package com.sarbondhu.app.ui.admin;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;

/** One display row in an admin list. badgeText may be null for no badge. */
public class AdminRow {

    final String id;
    final String title;
    final String subtitle;
    final String badgeText;
    @ColorRes
    final int badgeColor;
    /** Icon shown in the photo slot when there is no photo; 0 = row has no photo slot. */
    @DrawableRes
    int photoIcon;
    String photoUrl;
    boolean photoCircle;

    public AdminRow(String id, String title, String subtitle, String badgeText, @ColorRes int badgeColor) {
        this.id = id;
        this.title = title;
        this.subtitle = subtitle;
        this.badgeText = badgeText;
        this.badgeColor = badgeColor;
    }

    /** Gives the row a photo slot: the photo when there is one, otherwise the icon. */
    public AdminRow withPhoto(String url, @DrawableRes int icon, boolean circle) {
        photoUrl = url;
        photoIcon = icon;
        photoCircle = circle;
        return this;
    }
}
