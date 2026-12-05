package com.sportfield.ui.components;

import com.sportfield.ui.Theme;

import javax.swing.Icon;
import javax.swing.JLabel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

public final class IconManager {
    public enum Name {
        BALL, HOME, FIELD, TAG, SEARCH, CALENDAR, BOOKING, PAYMENT, CASH, BANK,
        USER, USERS, DASHBOARD, CHART, SETTINGS, LOGOUT, ADD, EDIT, DELETE,
        VIEW, ARROW_LEFT, ARROW_RIGHT, CHECK, WARNING, ERROR, FILTER, CLOSE,
        EYE, EYE_OFF, IMAGE, CLOCK, PHONE, MONEY, EXPORT, BADMINTON, SOCCER,
        BASKETBALL, TENNIS, MAP_PIN, TROPHY
    }

    private IconManager() { }

    public static Icon get(Name name) {
        return get(name, Theme.TEXT_SECONDARY, 20);
    }

    public static Icon get(Name name, Color color, int size) {
        return new VectorIcon(name, color, size);
    }

    public static JLabel label(Name name, Color color, int size) {
        return new JLabel(get(name, color, size));
    }

    private static final class VectorIcon implements Icon {
        private final Name name;
        private final Color color;
        private final int size;

        private VectorIcon(Name name, Color color, int size) {
            this.name = name;
            this.color = color;
            this.size = size;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.scale(size / 24.0, size / 24.0);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (name) {
                case BALL -> drawBall(g);
                case HOME -> drawHome(g);
                case FIELD -> drawField(g);
                case TAG -> drawTag(g);
                case SEARCH -> drawSearch(g);
                case CALENDAR -> drawCalendar(g);
                case BOOKING -> drawBooking(g);
                case PAYMENT -> drawPayment(g);
                case CASH, MONEY -> drawMoney(g);
                case BANK -> drawBank(g);
                case USER -> drawUser(g);
                case USERS -> drawUsers(g);
                case DASHBOARD -> drawDashboard(g);
                case CHART -> drawChart(g);
                case SETTINGS -> drawSettings(g);
                case LOGOUT -> drawLogout(g);
                case ADD -> drawPlus(g);
                case EDIT -> drawEdit(g);
                case DELETE -> drawDelete(g);
                case VIEW, EYE -> drawEye(g, false);
                case EYE_OFF -> drawEye(g, true);
                case ARROW_LEFT -> drawArrow(g, false);
                case ARROW_RIGHT -> drawArrow(g, true);
                case CHECK -> drawCheck(g);
                case WARNING -> drawWarning(g);
                case ERROR, CLOSE -> drawClose(g, name == Name.ERROR);
                case FILTER -> drawFilter(g);
                case IMAGE -> drawImage(g);
                case CLOCK -> drawClock(g);
                case PHONE -> drawPhone(g);
                case EXPORT -> drawExport(g);
                case BADMINTON -> drawRacket(g, true);
                case SOCCER -> drawBall(g);
                case BASKETBALL -> drawBasketball(g);
                case TENNIS -> drawRacket(g, false);
                case MAP_PIN -> drawMapPin(g);
                case TROPHY -> drawTrophy(g);
            }
            g.dispose();
        }

        private void drawBall(Graphics2D g) {
            g.draw(new Ellipse2D.Double(3, 3, 18, 18));
            Path2D pentagon = new Path2D.Double();
            pentagon.moveTo(12, 7);
            pentagon.lineTo(16, 10);
            pentagon.lineTo(14.5, 15);
            pentagon.lineTo(9.5, 15);
            pentagon.lineTo(8, 10);
            pentagon.closePath();
            g.draw(pentagon);
            g.drawLine(12, 3, 12, 7);
            g.draw(new Line2D.Double(3.8, 8, 8, 10));
            g.draw(new Line2D.Double(20.2, 8, 16, 10));
            g.draw(new Line2D.Double(5.5, 18, 9.5, 15));
            g.draw(new Line2D.Double(18.5, 18, 14.5, 15));
        }

        private void drawHome(Graphics2D g) {
            Path2D p = new Path2D.Double();
            p.moveTo(3, 11);
            p.lineTo(12, 4);
            p.lineTo(21, 11);
            p.moveTo(5.5, 10);
            p.lineTo(5.5, 20);
            p.lineTo(18.5, 20);
            p.lineTo(18.5, 10);
            p.moveTo(10, 20);
            p.lineTo(10, 14);
            p.lineTo(14, 14);
            p.lineTo(14, 20);
            g.draw(p);
        }

        private void drawField(Graphics2D g) {
            g.draw(new RoundRectangle2D.Double(3, 3, 18, 18, 2, 2));
            g.draw(new Line2D.Double(12, 3, 12, 21));
            g.draw(new Ellipse2D.Double(9, 9, 6, 6));
            g.draw(new Rectangle2D.Double(3, 8, 3, 8));
            g.draw(new Rectangle2D.Double(18, 8, 3, 8));
        }

        private void drawTag(Graphics2D g) {
            Path2D p = new Path2D.Double();
            p.moveTo(3, 5);
            p.lineTo(13, 5);
            p.lineTo(21, 12);
            p.lineTo(13, 20);
            p.lineTo(3, 20);
            p.closePath();
            g.draw(p);
            g.draw(new Ellipse2D.Double(6, 8, 2, 2));
        }

        private void drawSearch(Graphics2D g) {
            g.draw(new Ellipse2D.Double(3, 3, 13, 13));
            g.draw(new Line2D.Double(13, 13, 21, 21));
        }

        private void drawCalendar(Graphics2D g) {
            g.draw(new RoundRectangle2D.Double(3, 5, 18, 16, 2, 2));
            g.draw(new Line2D.Double(3, 9, 21, 9));
            g.draw(new Line2D.Double(8, 3, 8, 7));
            g.draw(new Line2D.Double(16, 3, 16, 7));
            g.draw(new Line2D.Double(8, 13, 8, 13.1));
            g.draw(new Line2D.Double(12, 13, 12, 13.1));
            g.draw(new Line2D.Double(16, 13, 16, 13.1));
            g.draw(new Line2D.Double(8, 17, 8, 17.1));
            g.draw(new Line2D.Double(12, 17, 12, 17.1));
        }

        private void drawBooking(Graphics2D g) {
            g.draw(new RoundRectangle2D.Double(5, 3, 14, 18, 2, 2));
            g.draw(new Line2D.Double(8, 7, 16, 7));
            g.draw(new Line2D.Double(8, 11, 13, 11));
            g.draw(new Path2D.Double() {{
                moveTo(8, 16);
                lineTo(10, 18);
                lineTo(16, 13);
            }});
        }

        private void drawPayment(Graphics2D g) {
            g.draw(new RoundRectangle2D.Double(2.5, 5, 19, 14, 2, 2));
            g.draw(new Line2D.Double(3, 9, 21, 9));
            g.draw(new Line2D.Double(6, 15, 11, 15));
        }

        private void drawMoney(Graphics2D g) {
            g.draw(new RoundRectangle2D.Double(3, 5, 18, 14, 2, 2));
            g.draw(new Ellipse2D.Double(9, 8, 6, 8));
            g.draw(new Line2D.Double(6, 8, 6, 8.1));
            g.draw(new Line2D.Double(18, 16, 18, 16.1));
        }

        private void drawBank(Graphics2D g) {
            Path2D roof = new Path2D.Double();
            roof.moveTo(3, 8);
            roof.lineTo(12, 3);
            roof.lineTo(21, 8);
            roof.closePath();
            g.draw(roof);
            g.draw(new Line2D.Double(3, 20, 21, 20));
            for (int x : new int[]{6, 10, 14, 18}) {
                g.draw(new Line2D.Double(x, 9, x, 18));
            }
        }

        private void drawUser(Graphics2D g) {
            g.draw(new Ellipse2D.Double(8, 3, 8, 8));
            g.draw(new Path2D.Double() {{
                moveTo(4, 21);
                curveTo(4, 15, 8, 13, 12, 13);
                curveTo(16, 13, 20, 15, 20, 21);
                closePath();
            }});
        }

        private void drawUsers(Graphics2D g) {
            g.draw(new Ellipse2D.Double(4, 4, 7, 7));
            g.draw(new Ellipse2D.Double(14, 5, 6, 6));
            g.draw(new Path2D.Double() {{
                moveTo(1, 20);
                curveTo(1, 15, 5, 13, 8, 13);
                curveTo(12, 13, 14, 16, 14, 20);
            }});
            g.draw(new Path2D.Double() {{
                moveTo(13, 14);
                curveTo(18, 13, 22, 16, 22, 20);
            }});
        }

        private void drawDashboard(Graphics2D g) {
            g.draw(new RoundRectangle2D.Double(3, 3, 18, 18, 2, 2));
            g.draw(new Line2D.Double(12, 3, 12, 21));
            g.draw(new Line2D.Double(3, 11, 21, 11));
            g.draw(new Line2D.Double(12, 16, 21, 16));
        }

        private void drawChart(Graphics2D g) {
            g.draw(new Line2D.Double(4, 20, 4, 4));
            g.draw(new Line2D.Double(4, 20, 21, 20));
            g.draw(new Rectangle2D.Double(7, 13, 3, 7));
            g.draw(new Rectangle2D.Double(13, 9, 3, 11));
            g.draw(new Rectangle2D.Double(19, 5, 3, 15));
        }

        private void drawSettings(Graphics2D g) {
            g.draw(new Ellipse2D.Double(8, 8, 8, 8));
            g.draw(new Ellipse2D.Double(10.5, 10.5, 3, 3));
            g.draw(new Line2D.Double(12, 2, 12, 6));
            g.draw(new Line2D.Double(12, 18, 12, 22));
            g.draw(new Line2D.Double(2, 12, 6, 12));
            g.draw(new Line2D.Double(18, 12, 22, 12));
            g.draw(new Line2D.Double(5, 5, 7.5, 7.5));
            g.draw(new Line2D.Double(16.5, 16.5, 19, 19));
            g.draw(new Line2D.Double(5, 19, 7.5, 16.5));
            g.draw(new Line2D.Double(16.5, 7.5, 19, 5));
        }

        private void drawLogout(Graphics2D g) {
            g.draw(new RoundRectangle2D.Double(3, 3, 10, 18, 1, 1));
            g.draw(new Line2D.Double(10, 12, 21, 12));
            g.draw(new Line2D.Double(17, 8, 21, 12));
            g.draw(new Line2D.Double(17, 16, 21, 12));
        }

        private void drawPlus(Graphics2D g) {
            g.draw(new Line2D.Double(12, 4, 12, 20));
            g.draw(new Line2D.Double(4, 12, 20, 12));
        }

        private void drawEdit(Graphics2D g) {
            Path2D pen = new Path2D.Double();
            pen.moveTo(4, 17);
            pen.lineTo(15, 6);
            pen.lineTo(19, 10);
            pen.lineTo(8, 21);
            pen.lineTo(3, 22);
            pen.closePath();
            g.draw(pen);
            g.draw(new Line2D.Double(13, 8, 17, 12));
        }

        private void drawDelete(Graphics2D g) {
            g.draw(new Line2D.Double(4, 6, 20, 6));
            g.draw(new Line2D.Double(9, 3, 15, 3));
            g.draw(new Path2D.Double() {{
                moveTo(6, 7);
                lineTo(7, 21);
                lineTo(17, 21);
                lineTo(18, 7);
            }});
            g.draw(new Line2D.Double(10, 10, 10, 18));
            g.draw(new Line2D.Double(14, 10, 14, 18));
        }

        private void drawEye(Graphics2D g, boolean crossed) {
            Path2D eye = new Path2D.Double();
            eye.moveTo(2, 12);
            eye.curveTo(7, 5, 17, 5, 22, 12);
            eye.curveTo(17, 19, 7, 19, 2, 12);
            g.draw(eye);
            g.draw(new Ellipse2D.Double(9, 9, 6, 6));
            if (crossed) g.draw(new Line2D.Double(4, 20, 20, 4));
        }

        private void drawArrow(Graphics2D g, boolean right) {
            double direction = right ? 1 : -1;
            double start = right ? 4 : 20;
            double end = right ? 20 : 4;
            g.draw(new Line2D.Double(start, 12, end, 12));
            g.draw(new Line2D.Double(end - 5 * direction, 7, end, 12));
            g.draw(new Line2D.Double(end - 5 * direction, 17, end, 12));
        }

        private void drawCheck(Graphics2D g) {
            g.draw(new Ellipse2D.Double(2, 2, 20, 20));
            g.draw(new Path2D.Double() {{
                moveTo(7, 12);
                lineTo(10.5, 15.5);
                lineTo(17, 8.5);
            }});
        }

        private void drawWarning(Graphics2D g) {
            Path2D p = new Path2D.Double();
            p.moveTo(12, 3);
            p.lineTo(22, 20);
            p.lineTo(2, 20);
            p.closePath();
            g.draw(p);
            g.draw(new Line2D.Double(12, 9, 12, 14));
            g.draw(new Ellipse2D.Double(11.5, 16.5, 1, 1));
        }

        private void drawClose(Graphics2D g, boolean circled) {
            if (circled) g.draw(new Ellipse2D.Double(2, 2, 20, 20));
            g.draw(new Line2D.Double(8, 8, 16, 16));
            g.draw(new Line2D.Double(16, 8, 8, 16));
        }

        private void drawFilter(Graphics2D g) {
            Path2D p = new Path2D.Double();
            p.moveTo(3, 5);
            p.lineTo(21, 5);
            p.lineTo(14, 13);
            p.lineTo(14, 20);
            p.lineTo(10, 18);
            p.lineTo(10, 13);
            p.closePath();
            g.draw(p);
        }

        private void drawImage(Graphics2D g) {
            g.draw(new RoundRectangle2D.Double(3, 4, 18, 16, 2, 2));
            g.draw(new Ellipse2D.Double(7, 7, 3, 3));
            Path2D hill = new Path2D.Double();
            hill.moveTo(5, 18);
            hill.lineTo(11, 12);
            hill.lineTo(14, 15);
            hill.lineTo(17, 11);
            hill.lineTo(20, 15);
            g.draw(hill);
        }

        private void drawClock(Graphics2D g) {
            g.draw(new Ellipse2D.Double(3, 3, 18, 18));
            g.draw(new Line2D.Double(12, 6, 12, 12));
            g.draw(new Line2D.Double(12, 12, 17, 14));
        }

        private void drawPhone(Graphics2D g) {
            g.draw(new RoundRectangle2D.Double(6, 2, 12, 20, 2, 2));
            g.draw(new Line2D.Double(9, 5, 15, 5));
            g.draw(new Ellipse2D.Double(11, 18, 2, 2));
        }

        private void drawExport(Graphics2D g) {
            g.draw(new Path2D.Double() {{
                moveTo(5, 16);
                lineTo(5, 20);
                lineTo(19, 20);
                lineTo(19, 16);
            }});
            g.draw(new Line2D.Double(12, 3, 12, 15));
            g.draw(new Line2D.Double(7, 10, 12, 15));
            g.draw(new Line2D.Double(17, 10, 12, 15));
        }

        private void drawRacket(Graphics2D g, boolean shuttle) {
            g.draw(new Ellipse2D.Double(4, 2, 13, 14));
            g.draw(new Line2D.Double(14, 14, 21, 21));
            g.draw(new Line2D.Double(7, 5, 14, 13));
            g.draw(new Line2D.Double(14, 5, 6, 13));
            if (shuttle) {
                g.draw(new Line2D.Double(3, 20, 6, 17));
                g.draw(new Line2D.Double(3, 20, 8, 20));
                g.draw(new Line2D.Double(6, 17, 8, 20));
            }
        }

        private void drawBasketball(Graphics2D g) {
            g.draw(new Ellipse2D.Double(3, 3, 18, 18));
            g.draw(new Path2D.Double() {{
                moveTo(12, 3);
                curveTo(6, 7, 6, 17, 12, 21);
            }});
            g.draw(new Path2D.Double() {{
                moveTo(12, 3);
                curveTo(18, 7, 18, 17, 12, 21);
            }});
            g.draw(new Path2D.Double() {{
                moveTo(3, 12);
                curveTo(8, 8, 16, 8, 21, 12);
            }});
            g.draw(new Path2D.Double() {{
                moveTo(3, 12);
                curveTo(8, 16, 16, 16, 21, 12);
            }});
        }

        private void drawMapPin(Graphics2D g) {
            Path2D pin = new Path2D.Double();
            pin.moveTo(12, 22);
            pin.curveTo(10, 19, 4, 12, 4, 9);
            pin.curveTo(4, 4, 8, 2, 12, 2);
            pin.curveTo(16, 2, 20, 4, 20, 9);
            pin.curveTo(20, 12, 14, 19, 12, 22);
            pin.closePath();
            g.draw(pin);
            g.draw(new Ellipse2D.Double(9, 6, 6, 6));
        }

        private void drawTrophy(Graphics2D g) {
            Path2D cup = new Path2D.Double();
            cup.moveTo(7, 3);
            cup.lineTo(17, 3);
            cup.lineTo(16, 12);
            cup.curveTo(15, 17, 9, 17, 8, 12);
            cup.closePath();
            g.draw(cup);
            g.draw(new Path2D.Double() {{
                moveTo(7, 5);
                lineTo(3, 5);
                lineTo(3, 8);
                curveTo(3, 11, 5, 12, 8, 12);
            }});
            g.draw(new Path2D.Double() {{
                moveTo(17, 5);
                lineTo(21, 5);
                lineTo(21, 8);
                curveTo(21, 11, 19, 12, 16, 12);
            }});
            g.draw(new Line2D.Double(12, 16, 12, 20));
            g.draw(new Line2D.Double(8, 21, 16, 21));
        }
    }
}
