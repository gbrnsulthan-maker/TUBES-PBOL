package com.sportfield.ui.admin;

import com.sportfield.model.*;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;

import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Panel grafik statistik sederhana berbasis Swing Graphics2D dari data reservasi aktual. */
public class StatisticsChartPanel extends JPanel {
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM");

    private final BarChart revenueChart =
            new BarChart("Pendapatan (Lunas)", new Color(22, 163, 74), true);
    private final BarChart countChart =
            new BarChart("Reservasi Non-Batal", Theme.PRIMARY, false);
    private final BarChart topFieldChart =
            new BarChart("Lapangan Terpopuler (Non-Batal)", new Color(139, 92, 246), false);

    public StatisticsChartPanel() {
        setLayout(new GridLayout(1, 3, 14, 0));
        setOpaque(false);
        setAlignmentX(LEFT_ALIGNMENT);
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));
        setPreferredSize(new Dimension(0, 200));
        add(wrap(revenueChart));
        add(wrap(countChart));
        add(wrap(topFieldChart));
    }

    private static CardPanel wrap(JComponent chart) {
        CardPanel card = new CardPanel();
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(12, 14, 12, 14));
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    public void setData(List<Reservation> rows) {
        Map<java.time.LocalDate, Long> revenueByDate = new TreeMap<>();
        Map<java.time.LocalDate, Long> countByDate = new TreeMap<>();
        Map<String, Long> countByField = new LinkedHashMap<>();

        for (Reservation r : rows) {
            if (r.payment().status() == Payment.Status.LUNAS) {
                revenueByDate.merge(r.date(), r.total(), Long::sum);
            }
            if (!r.cancelled()) {
                countByDate.merge(r.date(), 1L, Long::sum);
                countByField.merge(r.fieldName(), 1L, Long::sum);
            }
        }

        List<Entry> revEntries =
                revenueByDate.entrySet().stream()
                        .skip(Math.max(0, revenueByDate.size() - 6))
                        .map(e -> new Entry(e.getKey().format(SHORT_DATE), e.getValue()))
                        .toList();
        List<Entry> cntEntries =
                countByDate.entrySet().stream()
                        .skip(Math.max(0, countByDate.size() - 6))
                        .map(e -> new Entry(e.getKey().format(SHORT_DATE), e.getValue()))
                        .toList();
        List<Entry> fieldEntries =
                countByField.entrySet().stream()
                        .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                        .limit(5)
                        .map(e -> new Entry(shorten(e.getKey()), e.getValue()))
                        .toList();

        revenueChart.setEntries(revEntries);
        countChart.setEntries(cntEntries);
        topFieldChart.setEntries(fieldEntries);
    }

    private static String shorten(String name) {
        String s = name.replaceFirst("(?i)^Lapangan\\s+", "");
        return s.length() > 11 ? s.substring(0, 10) + "…" : s;
    }

    private record Entry(String label, long value) {}

    private static final class BarChart extends JPanel {
        private final String title;
        private final Color barColor;
        private final boolean money;
        private List<Entry> entries = List.of();

        BarChart(String title, Color barColor, boolean money) {
            this.title = title;
            this.barColor = barColor;
            this.money = money;
            setOpaque(false);
        }

        void setEntries(List<Entry> entries) {
            this.entries = entries;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
            g2.setColor(Theme.TEXT_PRIMARY);
            g2.drawString(title, 2, 16);

            if (entries.isEmpty()) {
                g2.setFont(Theme.FONT_SMALL);
                g2.setColor(Theme.TEXT_SECONDARY);
                g2.drawString("Belum ada data", 2, h / 2);
                g2.dispose();
                return;
            }

            long max = entries.stream().mapToLong(Entry::value).max().orElse(1L);
            if (max <= 0) max = 1L;

            int top = 34;
            int bottom = h - 22;
            int chartH = Math.max(20, bottom - top);
            int slotW = Math.max(24, (w - 8) / entries.size());
            int barW = Math.min(34, Math.max(12, slotW - 12));

            g2.setColor(Theme.BORDER);
            g2.drawLine(0, bottom, w, bottom);

            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            FontMetrics fm = g2.getFontMetrics();
            for (int i = 0; i < entries.size(); i++) {
                Entry e = entries.get(i);
                int barH = (int) Math.round((double) e.value() / max * chartH);
                int x = 4 + i * slotW + (slotW - barW) / 2;
                int y = bottom - barH;

                g2.setColor(barColor);
                g2.fillRoundRect(x, y, barW, barH, 6, 6);

                String valText =
                        money ? compactMoney(e.value()) : Long.toString(e.value());
                int vx = x + (barW - fm.stringWidth(valText)) / 2;
                g2.setColor(Theme.TEXT_PRIMARY);
                g2.drawString(valText, Math.max(0, vx), Math.max(top - 4, y - 3));

                int lx = x + (barW - fm.stringWidth(e.label())) / 2;
                g2.setColor(Theme.TEXT_SECONDARY);
                g2.drawString(e.label(), Math.max(0, lx), h - 6);
            }
            g2.dispose();
        }

        private static String compactMoney(long value) {
            if (value >= 1_000_000) return String.format("%.1fjt", value / 1_000_000.0);
            if (value >= 1_000) return (value / 1_000) + "rb";
            return DisplayFormat.money(value);
        }
    }
}
