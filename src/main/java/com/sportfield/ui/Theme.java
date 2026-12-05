package com.sportfield.ui;

import java.awt.*;
import java.util.Locale;

public final class Theme {

    private Theme() {}

    // ── Glass Morphism Colors ──
    public static final Color GLASS_WHITE_20   = new Color(255, 255, 255, 51);    // 20% opacity
    public static final Color GLASS_WHITE_30   = new Color(255, 255, 255, 76);    // 30% opacity
    public static final Color GLASS_WHITE_40   = new Color(255, 255, 255, 102);   // 40% opacity
    public static final Color GLASS_DARK_10    = new Color(0, 0, 0, 25);          // 10% opacity dark
    
    // ── Gradient Colors ──
    public static final Color GRADIENT_BLUE    = new Color(18, 73, 63);         // #228B22
    public static final Color GRADIENT_CYAN    = new Color(35, 166, 128);          // #00C9FF
    public static final Color GRADIENT_PURPLE  = new Color(26, 116, 95);         // #9C27B0

    // ── Warna Utama ──
    public static final Color PRIMARY         = new Color(23, 107, 69);          // Brand green #176B45
    public static final Color PRIMARY_HOVER   = new Color(13, 57, 51);
    public static final Color PRIMARY_LIGHT   = new Color(224, 244, 237);
    public static final Color ACCENT          = new Color(35, 166, 128);           // Green accent

    // ── Background ──
    public static final Color BG_MAIN         = new Color(243, 247, 246);         // Putih kebiruan (#F5F7FA)
    public static final Color BG_WHITE        = Color.WHITE;
    public static final Color BG_SIDEBAR      = new Color(250, 252, 251);     // Soft sidebar
    public static final Color BG_CARD         = Color.WHITE;     // Glass white 30%
    public static final Color BG_OVERLAY      = new Color(0, 0, 0, 40);           // Dark overlay 40%

    // ── Teks ──
    public static final Color TEXT_PRIMARY    = new Color(20, 38, 36);            // Hitam/navy (#111827)
    public static final Color TEXT_SECONDARY  = new Color(105, 122, 117);         // Abu-abu (#6B7280)
    public static final Color TEXT_WHITE      = Color.WHITE;
    public static final Color TEXT_SIDEBAR    = new Color(105, 122, 117);
    public static final Color TEXT_SIDEBAR_ACTIVE = Color.WHITE;

    // ── Status ──
    public static final Color SUCCESS         = new Color(34, 139, 34);           // Hijau (#22C55E)
    public static final Color WARNING         = new Color(245, 158, 11);          // Kuning/oranye (#F59E0B)
    public static final Color DANGER          = new Color(239, 68, 68);           // Merah (#EF4444)
    public static final Color INFO            = new Color(59, 130, 246);          // Biru (#3B82F6)
    public static final Color STATUS_SUCCESS_TEXT = new Color(21, 128, 61);
    public static final Color STATUS_SUCCESS_BG = new Color(220, 252, 231);
    public static final Color STATUS_WARNING_TEXT = new Color(161, 98, 7);
    public static final Color STATUS_WARNING_BG = new Color(254, 249, 195);
    public static final Color STATUS_DANGER_TEXT = new Color(185, 28, 28);
    public static final Color STATUS_DANGER_BG = new Color(254, 226, 226);
    public static final Color STATUS_NEUTRAL_TEXT = new Color(107, 114, 128);
    public static final Color STATUS_NEUTRAL_BG = new Color(243, 244, 246);

    public static Color statusForeground(String status) {
        switch (normalizeStatus(status)) {
            case "TERSEDIA":
            case "AKTIF":
            case "BUKA":
            case "DIKONFIRMASI":
            case "SELESAI":
            case "SUCCESS":
                return STATUS_SUCCESS_TEXT;
            case "MENUNGGU":
            case "MENUNGGU_PEMBAYARAN":
            case "BELUM_DIBAYAR":
            case "MENUNGGU_VERIFIKASI":
            case "TERISI":
                return STATUS_WARNING_TEXT;
            case "DIBATALKAN":
            case "DITOLAK":
            case "DIBLOKIR":
            case "TIDAK_TERSEDIA":
                return STATUS_DANGER_TEXT;
            default:
                return STATUS_NEUTRAL_TEXT;
        }
    }

    public static Color statusBackground(String status) {
        switch (normalizeStatus(status)) {
            case "TERSEDIA":
            case "AKTIF":
            case "BUKA":
            case "DIKONFIRMASI":
            case "SELESAI":
            case "SUCCESS":
                return STATUS_SUCCESS_BG;
            case "MENUNGGU":
            case "MENUNGGU_PEMBAYARAN":
            case "BELUM_DIBAYAR":
            case "MENUNGGU_VERIFIKASI":
            case "TERISI":
                return STATUS_WARNING_BG;
            case "DIBATALKAN":
            case "DITOLAK":
            case "DIBLOKIR":
            case "TIDAK_TERSEDIA":
                return STATUS_DANGER_BG;
            default:
                return STATUS_NEUTRAL_BG;
        }
    }

    private static String normalizeStatus(String status) {
        return status == null ? "" : status.trim().toUpperCase(Locale.ROOT)
                .replace(' ', '_').replace('-', '_');
    }

    // ── Border ──
    public static final Color BORDER          = new Color(225, 234, 230);         // Abu-abu terang (#E5E7EB)
    public static final Color BORDER_GLASS    = new Color(225, 234, 230);    // Glass border
    public static final Color BORDER_FOCUS    = PRIMARY;

    // ── Shadow ──
    public static final Color SHADOW          = new Color(18, 38, 63, 16);
    public static final Color SHADOW_GLASS    = new Color(18, 38, 63, 12);

    // ── Font ──
    public static final Font FONT_TITLE       = new Font("Segoe UI", Font.BOLD, 30);
    public static final Font FONT_SUBTITLE    = new Font("Segoe UI", Font.BOLD, 19);
    public static final Font FONT_HEADING     = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FONT_BODY        = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_SMALL       = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_SIDEBAR     = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_BUTTON      = new Font("Segoe UI", Font.BOLD, 14);

    // ── Dimensi ──
    public static final int SIDEBAR_WIDTH     = 252;
    public static final int CARD_RADIUS       = 20;           // Glass cards larger radius
    public static final int BUTTON_RADIUS     = 12;           // Rounder buttons
    public static final int INPUT_RADIUS      = 12;
    public static final int PADDING           = 24;
    public static final int PADDING_SM        = 12;
    public static final int PADDING_LG        = 32;

    // ── Dimensi Window ──
    public static final int WINDOW_WIDTH      = 1400;
    public static final int WINDOW_HEIGHT     = 900;
}
