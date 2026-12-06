package com.sportfield.ui.components;

import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.*;

/** Offline photographs, shared image cache, and one timer per visible carousel. */
public final class PhotoCarouselPanel extends JPanel {
    private static final int INTERVAL_MS = 5000;
    private static final int TRANSITION_MS = 600;
    private final List<BufferedImage> images;
    private final Timer timer;
    private int currentIndex;
    private boolean animating;
    private long transitionStarted;
    private double progress;
    private BufferedImage[] croppedImages;
    private int cachedWidth, cachedHeight;

    private static final class Photos {
        private static final List<BufferedImage> IMAGES = load();

        private static List<BufferedImage> load() {
            List<BufferedImage> result = new ArrayList<>();
            for (String name :
                    List.of("tennis.jpg", "badminton.jpg", "basketball.jpg", "futsal.jpg")) {
                String path = "/images/auth/" + name;
                try (var stream = PhotoCarouselPanel.class.getResourceAsStream(path)) {
                    if (stream == null) throw new IOException("Resource tidak ditemukan: " + path);
                    BufferedImage image = ImageIO.read(stream);
                    if (image == null) throw new IOException("Foto tidak dapat dibaca: " + path);
                    result.add(image);
                } catch (IOException e) {
                    throw new IllegalStateException("Gagal memuat foto autentikasi.", e);
                }
            }
            return List.copyOf(result);
        }
    }

    /** Called once during startup, before the EDT opens the window. */
    public static void preload() {
        Photos.IMAGES.size();
    }

    public PhotoCarouselPanel() {
        images = Photos.IMAGES;
        setOpaque(false);
        setMinimumSize(new Dimension(0, 0));
        setPreferredSize(new Dimension(0, 0));
        getAccessibleContext()
                .setAccessibleName("Fotografi tenis, badminton, basketball, dan futsal");
        timer = new Timer(INTERVAL_MS, e -> advance());
        timer.setCoalesce(true);
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) updateTimer();
        });
    }

    private void updateTimer() {
        timer.stop();
        animating = false;
        progress = 0;
        if (isShowing()) {
            timer.setInitialDelay(INTERVAL_MS);
            timer.setDelay(INTERVAL_MS);
            timer.start();
        }
        repaint();
    }

    private void advance() {
        if (!isShowing()) {
            updateTimer();
            return;
        }
        if (!animating) {
            animating = true;
            transitionStarted = System.nanoTime();
            timer.setInitialDelay(16);
            timer.setDelay(16);
            timer.restart();
        }
        progress =
                Math.min(
                        1, (System.nanoTime() - transitionStarted) / (TRANSITION_MS * 1_000_000.0));
        if (progress >= 1) {
            currentIndex = (currentIndex + 1) % images.size();
            animating = false;
            progress = 0;
            timer.setInitialDelay(INTERVAL_MS - TRANSITION_MS);
            timer.setDelay(INTERVAL_MS - TRANSITION_MS);
            timer.restart();
        }
        repaint();
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int width = getWidth(), height = getHeight();
        if (width <= 0 || height <= 0) return;
        cacheCrop(width, height);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.clip(new RoundRectangle2D.Double(0, 0, width, height, 28, 28));
        double eased = (1 - Math.cos(Math.PI * progress)) / 2;
        int offset = (int) Math.round(width * eased);
        g.drawImage(croppedImages[currentIndex], -offset, 0, null);
        if (animating)
            g.drawImage(croppedImages[(currentIndex + 1) % images.size()], width - offset, 0, null);
        int spacing = 17, startX = (width - (images.size() - 1) * spacing) / 2;
        for (int i = 0; i < images.size(); i++) {
            g.setColor(new Color(0, 0, 0, 65));
            g.fillOval(startX + i * spacing - 5, height - 30, 10, 10);
            g.setColor(new Color(255, 255, 255, i == currentIndex ? 245 : 125));
            g.fillOval(startX + i * spacing - 3, height - 28, 6, 6);
        }
        g.dispose();
    }

    /** Rescale only when the panel dimensions change, never during individual animation frames. */
    private void cacheCrop(int width, int height) {
        if (croppedImages != null && cachedWidth == width && cachedHeight == height) return;
        croppedImages = new BufferedImage[images.size()];
        cachedWidth = width;
        cachedHeight = height;
        for (int i = 0; i < images.size(); i++) {
            BufferedImage image = images.get(i);
            BufferedImage cropped = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = cropped.createGraphics();
            g.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double scale =
                    Math.max(
                            (double) width / image.getWidth(), (double) height / image.getHeight());
            int scaledWidth = (int) Math.ceil(image.getWidth() * scale),
                    scaledHeight = (int) Math.ceil(image.getHeight() * scale);
            g.drawImage(
                    image,
                    (width - scaledWidth) / 2,
                    (height - scaledHeight) / 2,
                    scaledWidth,
                    scaledHeight,
                    null);
            g.dispose();
            croppedImages[i] = cropped;
        }
    }
}
