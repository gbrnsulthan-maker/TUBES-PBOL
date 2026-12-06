package com.sportfield.ui;

import java.awt.*;

public final class Theme {

    private Theme() {}

    // ── Glass / Overlay Colors ──
    public static final Color GLASS_WHITE_20   = new Color(255, 255, 255, 51);
    public static final Color GLASS_WHITE_30   = new Color(255, 255, 255, 76);
    public static final Color GLASS_WHITE_40   = new Color(255, 255, 255, 102);
    public static final Color GLASS_DARK_10    = new Color(0, 0, 0, 25);

    // ── Brand & Accent Colors (SportField Emerald) ──
    public static final Color GRADIENT_BLUE    = new Color(17, 94, 89);
    public static final Color GRADIENT_CYAN    = new Color(21, 128, 61);
    public static final Color GRADIENT_PURPLE  = new Color(100, 116, 139);

    // ── Warna Utama ──
    public static final Color PRIMARY          = new Color(31, 83, 65);           // #1F5341
    public static final Color PRIMARY_HOVER    = new Color(23, 65, 50);           // #174132
    public static final Color PRIMARY_LIGHT    = new Color(231, 239, 234);        // #E7EFEA
    public static final Color ACCENT           = new Color(16, 185, 129);         // #10B981

    // ── Background ──
    public static final Color BG_MAIN          = new Color(247, 248, 246);        // #F7F8F6
    public static final Color BG_WHITE         = Color.WHITE;
    public static final Color BG_SIDEBAR       = new Color(242, 244, 241);        // #F2F4F1
    public static final Color BG_CARD          = Color.WHITE;
    public static final Color BG_OVERLAY       = new Color(15, 23, 42, 40);

    // ── Teks ──
    public static final Color TEXT_PRIMARY     = new Color(36, 40, 37);           // #242825
    public static final Color TEXT_SECONDARY   = new Color(113, 117, 113);        // #717571
    public static final Color TEXT_WHITE       = Color.WHITE;
    public static final Color TEXT_SIDEBAR     = new Color(82, 88, 83);           // #525853
    public static final Color TEXT_SIDEBAR_ACTIVE = PRIMARY;

    // ── Status ──
    public static final Color SUCCESS          = new Color(22, 163, 74);          // #16A34A
    public static final Color WARNING          = new Color(217, 119, 6);          // #D97706
    public static final Color DANGER           = new Color(220, 38, 38);          // #DC2626
    public static final Color INFO             = new Color(37, 99, 235);          // #2563EB

    // ── Border ──
    public static final Color BORDER           = new Color(229, 231, 235);        // #E5E7EB
    public static final Color BORDER_GLASS     = new Color(229, 231, 235);
    public static final Color BORDER_FOCUS     = PRIMARY;

    // ── Shadow ──
    public static final Color SHADOW           = new Color(15, 23, 42, 6);
    public static final Color SHADOW_GLASS     = new Color(15, 23, 42, 6);

    // ── Font ──
    public static final Font FONT_TITLE        = new Font("Segoe UI", Font.PLAIN, 28);
    public static final Font FONT_SUBTITLE     = new Font("Segoe UI", Font.PLAIN, 18);
    public static final Font FONT_HEADING      = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_BODY         = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL        = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_SIDEBAR      = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BUTTON       = new Font("Segoe UI", Font.PLAIN, 13);

    // ── Dimensi ──
    public static final int SIDEBAR_WIDTH      = 216;
    public static final int CARD_RADIUS        = 16;
    public static final int BUTTON_RADIUS      = 8;
    public static final int INPUT_RADIUS       = 8;
    public static final int PADDING            = 24;
    public static final int PADDING_SM         = 12;
    public static final int PADDING_LG         = 32;

    // ── Dimensi Window (nyaman untuk 1366x768 ke atas) ──
    public static final int WINDOW_WIDTH       = 1280;
    public static final int WINDOW_HEIGHT      = 740;
}
