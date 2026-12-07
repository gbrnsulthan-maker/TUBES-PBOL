package com.sportfield.ui.admin;

import com.sportfield.model.Payment;
import com.sportfield.model.Reservation;
import com.sportfield.ui.DisplayFormat;
import com.sportfield.ui.Theme;
import com.sportfield.ui.components.CardPanel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Three lightweight report charts drawn with Swing and Graphics2D. */
public class StatisticsChartPanel extends JPanel {
    private enum Grouping {
        DAY,
        WEEK,
        MONTH
    }

    private record Entry(String label, long value) {}

    private final ChartCanvas revenueChart =
            new ChartCanvas("Pendapatan (Lunas)", ChartType.VERTICAL, new Color(22, 163, 74), true);
    private final ChartCanvas countChart =
            new ChartCanvas("Reservasi Non-Batal", ChartType.LINE, Theme.PRIMARY, false);
    private final ChartCanvas topFieldChart =
            new ChartCanvas(
                    "Lapangan Terpopuler (Non-Batal)",
                    ChartType.HORIZONTAL,
                    new Color(126, 111, 201),
                    false);

    private enum ChartType {
        VERTICAL,
        LINE,
        HORIZONTAL
    }

    public StatisticsChartPanel() {
        setLayout(new java.awt.GridLayout(1, 3, 14, 0));
        setOpaque(false);
        setAlignmentX(LEFT_ALIGNMENT);
        setPreferredSize(new java.awt.Dimension(0, 184));
        setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 184));
        add(wrap(revenueChart));
        add(wrap(countChart));
        add(wrap(topFieldChart));
    }

    private static CardPanel wrap(JComponent chart) {
        CardPanel card = new CardPanel();
        card.setLayout(new java.awt.BorderLayout());
        card.setBorder(new EmptyBorder(10, 12, 10, 12));
        card.add(chart, java.awt.BorderLayout.CENTER);
        return card;
    }

    public void setData(List<Reservation> rows) {
        if (rows.isEmpty()) {
            setData(rows, null, null);
            return;
        }
        LocalDate from = rows.stream().map(Reservation::date).min(LocalDate::compareTo).orElseThrow();
        LocalDate to = rows.stream().map(Reservation::date).max(LocalDate::compareTo).orElseThrow();
        setData(rows, from, to);
    }

    public void setData(List<Reservation> rows, LocalDate from, LocalDate to) {
        if (rows.isEmpty() || from == null || to == null || from.isAfter(to)) {
            revenueChart.setEntries(List.of());
            countChart.setEntries(List.of());
            topFieldChart.setEntries(List.of());
            return;
        }

        Grouping grouping = grouping(from, to);
        Map<LocalDate, Long> revenueByDate = new TreeMap<>();
        Map<LocalDate, Long> reservationsByDate = new TreeMap<>();
        Map<String, Long> reservationsByField = new LinkedHashMap<>();

        for (LocalDate date = firstBucket(from, grouping);
                !date.isAfter(to);
                date = nextBucket(date, grouping)) {
            revenueByDate.put(date, 0L);
            reservationsByDate.put(date, 0L);
        }

        for (Reservation row : rows) {
            if (row.date().isBefore(from) || row.date().isAfter(to)) continue;
            LocalDate bucket = bucketFor(row.date(), from, grouping);
            if (row.payment().status() == Payment.Status.LUNAS) {
                revenueByDate.merge(bucket, row.total(), Long::sum);
            }
            if (isNonCancelled(row)) {
                reservationsByDate.merge(bucket, 1L, Long::sum);
                reservationsByField.merge(row.fieldName(), 1L, Long::sum);
            }
        }

        DateTimeFormatter dayFormat = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id-ID"));
        DateTimeFormatter monthFormat =
                DateTimeFormatter.ofPattern("MMM uuuu", Locale.forLanguageTag("id-ID"));
        List<Entry> revenueEntries =
                toEntries(revenueByDate, grouping == Grouping.MONTH ? monthFormat : dayFormat);
        List<Entry> countEntries =
                toEntries(reservationsByDate, grouping == Grouping.MONTH ? monthFormat : dayFormat);
        List<Entry> fieldEntries =
                reservationsByField.entrySet().stream()
                        .sorted(
                                Map.Entry.<String, Long>comparingByValue()
                                        .reversed()
                                        .thenComparing(Map.Entry::getKey))
                        .limit(5)
                        .map(entry -> new Entry(entry.getKey(), entry.getValue()))
                        .toList();

        revenueChart.setEntries(revenueEntries);
        countChart.setEntries(countEntries);
        topFieldChart.setEntries(fieldEntries);
    }

    private static boolean isNonCancelled(Reservation row) {
        Reservation.Status status = row.displayStatus();
        return status != Reservation.Status.DIBATALKAN && status != Reservation.Status.KEDALUWARSA;
    }

    private static List<Entry> toEntries(
            Map<LocalDate, Long> values, DateTimeFormatter formatter) {
        return values.entrySet().stream()
                .map(entry -> new Entry(entry.getKey().format(formatter), entry.getValue()))
                .toList();
    }

    private static Grouping grouping(LocalDate from, LocalDate to) {
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days <= 14) return Grouping.DAY;
        if (days <= 90) return Grouping.WEEK;
        return Grouping.MONTH;
    }

    private static LocalDate firstBucket(LocalDate from, Grouping grouping) {
        return grouping == Grouping.MONTH ? from.withDayOfMonth(1) : from;
    }

    private static LocalDate nextBucket(LocalDate date, Grouping grouping) {
        return switch (grouping) {
            case DAY -> date.plusDays(1);
            case WEEK -> date.plusWeeks(1);
            case MONTH -> date.plusMonths(1);
        };
    }

    private static LocalDate bucketFor(LocalDate date, LocalDate from, Grouping grouping) {
        return switch (grouping) {
            case DAY -> date;
            case WEEK -> from.plusWeeks(ChronoUnit.DAYS.between(from, date) / 7);
            case MONTH -> date.withDayOfMonth(1);
        };
    }

    private static final class ChartCanvas extends JPanel {
        private final String title;
        private final ChartType type;
        private final Color color;
        private final boolean money;
        private List<Entry> entries = List.of();

        private ChartCanvas(String title, ChartType type, Color color, boolean money) {
            this.title = title;
            this.type = type;
            this.color = color;
            this.money = money;
            setOpaque(false);
        }

        private void setEntries(List<Entry> rows) {
            entries = List.copyOf(rows);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(Theme.FONT_HEADING.deriveFont(Font.BOLD, 15f));
            g.setColor(Theme.TEXT_PRIMARY);
            g.drawString(title, 2, 17);

            if (entries.isEmpty()) {
                g.setFont(Theme.FONT_BODY);
                g.setColor(Theme.TEXT_SECONDARY);
                drawCentered(g, "Belum ada data pada periode ini", getWidth(), getHeight() / 2 + 8);
            } else {
                switch (type) {
                    case VERTICAL -> paintVertical(g);
                    case LINE -> paintLine(g);
                    case HORIZONTAL -> paintHorizontal(g);
                }
            }
            g.dispose();
        }

        private void paintVertical(Graphics2D g) {
            int left = money ? 58 : 34;
            int right = getWidth() - 7;
            int top = 35;
            int bottom = getHeight() - 25;
            int plotWidth = right - left;
            int plotHeight = bottom - top;
            long maxValue = entries.stream().mapToLong(Entry::value).max().orElse(0);
            long step = niceStep(maxValue);
            long scale = Math.max(step, niceCeiling(maxValue, step));
            drawVerticalGrid(g, left, right, top, bottom, scale, step);

            int slot = Math.max(1, plotWidth / entries.size());
            int barWidth = Math.min(28, Math.max(6, slot - 10));
            for (int i = 0; i < entries.size(); i++) {
                Entry entry = entries.get(i);
                int height = (int) Math.round((double) entry.value() / scale * plotHeight);
                int x = left + i * slot + (slot - barWidth) / 2;
                int y = bottom - height;
                g.setColor(color);
                if (height > 0) g.fillRoundRect(x, y, barWidth, height, 6, 6);
                if (showLabel(i, entries.size())) {
                    drawCentered(
                            g,
                            entry.label(),
                            x + barWidth / 2,
                            getHeight() - 6,
                            slot - 2);
                }
            }
        }

        private void paintLine(Graphics2D g) {
            int left = 34;
            int right = getWidth() - 9;
            int top = 35;
            int bottom = getHeight() - 25;
            int plotWidth = right - left;
            int plotHeight = bottom - top;
            long maxValue = entries.stream().mapToLong(Entry::value).max().orElse(0);
            long step = niceStep(maxValue);
            long scale = Math.max(step, niceCeiling(maxValue, step));
            drawVerticalGrid(g, left, right, top, bottom, scale, step);

            double stepX = entries.size() == 1 ? 0 : (double) plotWidth / (entries.size() - 1);
            Path2D area = new Path2D.Double();
            Path2D line = new Path2D.Double();
            for (int i = 0; i < entries.size(); i++) {
                double x = entries.size() == 1 ? left + plotWidth / 2.0 : left + i * stepX;
                double y =
                        bottom
                                - (double) entries.get(i).value() / scale * plotHeight;
                if (i == 0) {
                    line.moveTo(x, y);
                    area.moveTo(x, bottom);
                    area.lineTo(x, y);
                } else {
                    line.lineTo(x, y);
                    area.lineTo(x, y);
                }
                if (showLabel(i, entries.size())) {
                    drawCentered(g, entries.get(i).label(), (int) x, getHeight() - 6, 56);
                }
            }
            area.lineTo(
                    entries.size() == 1 ? left + plotWidth / 2.0 : left + (entries.size() - 1) * stepX,
                    bottom);
            area.closePath();
            g.setColor(new Color(22, 163, 74, 38));
            g.fill(area);
            g.setColor(color);
            g.setStroke(new BasicStroke(2f));
            g.draw(line);
            g.setColor(color);
            for (int i = 0; i < entries.size(); i++) {
                double x = entries.size() == 1 ? left + plotWidth / 2.0 : left + i * stepX;
                double y = bottom - (double) entries.get(i).value() / scale * plotHeight;
                g.fillOval((int) x - 3, (int) y - 3, 6, 6);
            }
        }

        private void paintHorizontal(Graphics2D g) {
            int labelWidth = Math.min(142, Math.max(90, getWidth() * 2 / 5));
            int left = labelWidth;
            int right = getWidth() - 22;
            int top = 37;
            int bottom = getHeight() - 18;
            int plotWidth = right - left;
            int rows = entries.size();
            double rowHeight = (double) (bottom - top) / Math.max(1, rows);
            long maxValue = entries.stream().mapToLong(Entry::value).max().orElse(0);
            long step = niceStep(maxValue);
            long scale = Math.max(step, niceCeiling(maxValue, step));
            drawHorizontalGrid(g, left, right, top, bottom, scale, step);

            Font labelFont = Theme.FONT_SMALL.deriveFont(10f);
            g.setFont(labelFont);
            FontMetrics metrics = g.getFontMetrics();
            for (int i = 0; i < rows; i++) {
                Entry entry = entries.get(i);
                int yTop = top + (int) Math.round(i * rowHeight);
                int yBottom = top + (int) Math.round((i + 1) * rowHeight);
                int centerY = (yTop + yBottom) / 2;
                List<String> lines = wrap(entry.label(), labelWidth - 8, metrics);
                int maxLines = Math.max(1, (int) (rowHeight / metrics.getHeight()));
                if (lines.size() > maxLines) {
                    lines = lines.subList(0, maxLines);
                    String last = lines.get(lines.size() - 1);
                    while (!last.isEmpty() && metrics.stringWidth(last + "…") > labelWidth - 8) {
                        last = last.substring(0, last.length() - 1);
                    }
                    lines.set(lines.size() - 1, last + "…");
                }
                int textHeight = lines.size() * metrics.getHeight();
                int baseline = centerY - textHeight / 2 + metrics.getAscent();
                g.setColor(Theme.TEXT_SECONDARY);
                for (String line : lines) {
                    g.drawString(line, 2, baseline);
                    baseline += metrics.getHeight();
                }

                int barWidth = (int) Math.round((double) entry.value() / scale * plotWidth);
                int barHeight = Math.min(16, Math.max(8, (int) rowHeight - 8));
                g.setColor(color);
                g.fillRoundRect(left, centerY - barHeight / 2, barWidth, barHeight, 7, 7);
                g.setColor(Theme.TEXT_PRIMARY);
                g.setFont(Theme.FONT_SMALL);
                g.drawString(
                        Long.toString(entry.value()),
                        Math.min(right - 10, left + barWidth + 5),
                        centerY + 4);
                g.setFont(labelFont);
            }
        }

        private void drawVerticalGrid(
                Graphics2D g, int left, int right, int top, int bottom, long scale, long step) {
            Font axisFont = Theme.FONT_SMALL.deriveFont(9.5f);
            g.setFont(axisFont);
            FontMetrics metrics = g.getFontMetrics();
            for (long value = 0; value <= scale; value += step) {
                int y = bottom - (int) Math.round((double) value / scale * (bottom - top));
                g.setColor(new Color(232, 235, 233));
                g.drawLine(left, y, right, y);
                String label = money ? compactMoney(value) : Long.toString(value);
                g.setColor(Theme.TEXT_SECONDARY);
                g.drawString(label, left - metrics.stringWidth(label) - 5, y + 3);
                if (value > Long.MAX_VALUE - step) break;
            }
        }

        private void drawHorizontalGrid(
                Graphics2D g, int left, int right, int top, int bottom, long scale, long step) {
            Font axisFont = Theme.FONT_SMALL.deriveFont(9.5f);
            g.setFont(axisFont);
            for (long value = 0; value <= scale; value += step) {
                int x = left + (int) Math.round((double) value / scale * (right - left));
                g.setColor(new Color(232, 235, 233));
                g.drawLine(x, top, x, bottom);
                String label = Long.toString(value);
                g.setColor(Theme.TEXT_SECONDARY);
                drawCentered(g, label, x, getHeight() - 3, 35);
                if (value > Long.MAX_VALUE - step) break;
            }
        }

        private static boolean showLabel(int index, int size) {
            int interval = Math.max(1, (int) Math.ceil(size / 6.0));
            return index % interval == 0 || index == size - 1;
        }

        private static long niceStep(long max) {
            if (max <= 0) return 1;
            double raw = max / 4.0;
            double power = Math.pow(10, Math.floor(Math.log10(raw)));
            double unit = raw / power;
            double multiplier = unit <= 1 ? 1 : unit <= 2 ? 2 : unit <= 5 ? 5 : 10;
            return Math.max(1, (long) Math.ceil(multiplier * power));
        }

        private static long niceCeiling(long value, long step) {
            if (value <= 0) return step;
            return (long) Math.ceil((double) value / step) * step;
        }

        private static String compactMoney(long value) {
            if (value >= 1_000_000) {
                return "Rp "
                        + String.format(
                                Locale.forLanguageTag("id-ID"), "%.1f jt", value / 1_000_000.0);
            }
            if (value >= 1_000) return "Rp " + (value / 1_000) + " rb";
            return "Rp " + DisplayFormat.money(value);
        }

        private static List<String> wrap(String text, int width, FontMetrics metrics) {
            List<String> result = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String word : text.split("\\s+")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (metrics.stringWidth(candidate) <= width) {
                    line.setLength(0);
                    line.append(candidate);
                } else if (line.isEmpty()) {
                    String part = "";
                    for (int i = 0; i < word.length(); i++) {
                        String next = part + word.charAt(i);
                        if (!part.isEmpty() && metrics.stringWidth(next) > width) {
                            result.add(part);
                            part = "";
                        }
                        part += word.charAt(i);
                    }
                    line.append(part);
                } else {
                    result.add(line.toString());
                    line.setLength(0);
                    line.append(word);
                }
            }
            if (!line.isEmpty()) result.add(line.toString());
            return result.isEmpty() ? List.of(text) : result;
        }

        private static void drawCentered(Graphics2D g, String text, int width, int y) {
            drawCentered(g, text, width / 2, y, width);
        }

        private static void drawCentered(Graphics2D g, String text, int x, int y, int maxWidth) {
            FontMetrics metrics = g.getFontMetrics();
            String shown = text;
            while (!shown.isEmpty() && metrics.stringWidth(shown) > maxWidth) {
                shown = shown.substring(0, shown.length() - 1);
            }
            int drawX = x - metrics.stringWidth(shown) / 2;
            g.drawString(shown, drawX, y);
        }
    }
}
