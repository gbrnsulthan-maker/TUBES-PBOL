package com.sportfield;

import com.formdev.flatlaf.FlatLightLaf;
import com.sportfield.database.Database;
import com.sportfield.service.AuthService;
import com.sportfield.service.FieldService;
import com.sportfield.ui.MainFrame;
import com.sportfield.ui.components.PhotoCarouselPanel;

import java.awt.*;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.HashSet;
import java.util.Set;

import javax.imageio.ImageIO;
import javax.swing.*;

/** Real-window authentication checks, screenshots, and carousel lifecycle/timing checks. */
public final class AuthUiTest {
    private static MainFrame frame;
    private static Object login, register;
    private static PhotoCarouselPanel loginPhoto, registerPhoto;
    private static long longestEdtRoundTrip;
    private static final Path screenshots =
            Path.of("build", "auth-preview-" + System.currentTimeMillis());

    @FunctionalInterface
    interface Action {
        void run() throws Exception;
    }

    private static void ui(Action action) throws Exception {
        long start = System.nanoTime();
        SwingUtilities.invokeAndWait(() -> {
            try {
                action.run();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        longestEdtRoundTrip =
                Math.max(longestEdtRoundTrip, (System.nanoTime() - start) / 1_000_000);
    }

    private static Object field(Object object, String name) throws Exception {
        Field f = object.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(object);
    }

    private static <T extends Component> T find(Container parent, Class<T> type) {
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) return type.cast(child);
            if (child instanceof Container c) {
                T found = find(c, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void idle() throws Exception {
        for (int i = 0; i < 600; i++) {
            boolean[] busy = {true};
            ui(() -> busy[0] = (boolean) field(frame, "busy"));
            if (!busy[0]) return;
            Thread.sleep(25);
        }
        throw new AssertionError("Worker timeout");
    }

    private static void click(Object panel, String name) throws Exception {
        ui(() -> ((JButton) field(panel, name)).doClick());
    }

    private static void screenshot(String name) throws Exception {
        Thread.sleep(150);
        java.awt.image.BufferedImage[] image = {null};
        SwingUtilities.invokeAndWait(() -> {
            image[0] =
                    new java.awt.image.BufferedImage(
                            frame.getWidth(),
                            frame.getHeight(),
                            java.awt.image.BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image[0].createGraphics();
            frame.paint(g);
            g.dispose();
        });
        Files.createDirectories(screenshots);
        ImageIO.write(image[0], "png", screenshots.resolve(name + ".png").toFile());
    }

    private static void input(Object panel, String name, String value) throws Exception {
        ((JTextField) field(panel, name)).setText(value);
    }

    public static void main(String[] args) {
        try {
            Path directory = Files.createTempDirectory("sportfield-auth-ui-");
            Database db = TestDatabases.create(directory);
            db.initialize();
            AuthService auth = new AuthService(db);
            auth.createInitialAdmin();
            new FieldService(db).seedFields();
            PhotoCarouselPanel.preload();
            FlatLightLaf.setup();
            ui(() -> {
                frame = new MainFrame(db);
                frame.setSize(1366, 768);
                frame.setLocation(10, 10);
                frame.setVisible(true);
                login = field(frame, "loginPanel");
                register = field(frame, "registerPanel");
                loginPhoto = find((Container) login, PhotoCarouselPanel.class);
                registerPhoto = find((Container) register, PhotoCarouselPanel.class);
                check(loginPhoto != null && registerPhoto != null, "Carousel missing");
            });
            screenshot("auth-login");
            ui(() -> {
                check(((Timer) field(loginPhoto, "timer")).isRunning(), "Visible carousel stopped");
                check(
                        !((Timer) field(registerPhoto, "timer")).isRunning(),
                        "Hidden carousel running");
                check(
                        field(loginPhoto, "images") == field(registerPhoto, "images"),
                        "Images loaded twice");
                double ratio = (double) loginPhoto.getWidth() / loginPhoto.getParent().getWidth();
                check(ratio > 0.56 && ratio < 0.65, "Photo proportion: " + ratio);
            });
            click(login, "registerLink");
            screenshot("auth-register");
            ui(() -> {
                check(
                        !((Timer) field(loginPhoto, "timer")).isRunning(),
                        "Login timer did not stop");
                check(
                        ((Timer) field(registerPhoto, "timer")).isRunning(),
                        "Registration timer not started");
                JScrollPane scroll = find((Container) register, JScrollPane.class);
                scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMaximum());
            });
            screenshot("auth-register-bottom");
            ui(() -> {
                JButton submit = (JButton) field(register, "registerButton");
                Rectangle visible = submit.getVisibleRect();
                check(visible.height == submit.getHeight(), "Register button not reachable");
                input(register, "namaField", "A");
                input(register, "emailField", "bad");
            });
            click(register, "registerButton");
            idle();
            ui(() ->
                    check(
                            !((JTextArea) field(register, "errorLabel")).getText().isBlank(),
                            "Registration validation missing"));
            ui(() -> {
                input(register, "namaField", "Photo Tester");
                input(register, "emailField", "photo@example.com");
                input(register, "noHpField", "081234567890");
                input(register, "passwordField", "secret123");
                input(register, "confirmPasswordField", "wrong123");
            });
            click(register, "registerButton");
            idle();
            ui(() ->
                    check(
                            !((JTextArea) field(register, "errorLabel")).getText().isBlank(),
                            "Password confirmation validation missing"));
            ui(() -> input(register, "confirmPasswordField", "secret123"));
            click(register, "registerButton");
            idle();
            check(
                    auth.login("photo@example.com", "secret123") != null,
                    "Registration not persisted");
            ui(() -> {
                check(((JPanel) login).isShowing(), "Registration did not return to login");
                input(login, "emailField", "photo@example.com");
                input(login, "passwordField", "wrong123");
            });
            click(login, "loginButton");
            idle();
            ui(() ->
                    check(
                            !((JTextArea) field(login, "errorLabel")).getText().isBlank(),
                            "Invalid login error missing"));
            ui(() -> {
                input(login, "passwordField", "");
                ((JTextArea) field(login, "errorLabel")).setText("");
            });

            // Observe a complete real-time cycle, including the last -> first transition.
            Set<Integer> seen = new HashSet<>();
            boolean[] returned = {false};
            boolean[] transitionCaptured = {false};
            Rectangle[] formBounds = {null};
            ui(() -> formBounds[0] = ((JTextField) field(login, "emailField")).getBounds());
            longestEdtRoundTrip = 0;
            long deadline = System.nanoTime() + 23_000_000_000L;
            while (System.nanoTime() < deadline && !returned[0]) {
                boolean[] transitioning = {false};
                ui(() -> {
                    int index = (int) field(loginPhoto, "currentIndex");
                    seen.add(index);
                    if (seen.size() == 4 && index == 0) returned[0] = true;
                    transitioning[0] =
                            (boolean) field(loginPhoto, "animating")
                                    && (double) field(loginPhoto, "progress") > 0.35;
                    check(
                            formBounds[0].equals(
                                    ((JTextField) field(login, "emailField")).getBounds()),
                            "Form moved during slide");
                });
                if (transitioning[0] && !transitionCaptured[0]) {
                    screenshot("auth-transition");
                    transitionCaptured[0] = true;
                }
                Thread.sleep(30);
            }
            check(
                    returned[0] && transitionCaptured[0],
                    "Carousel did not complete four-photo cycle");
            check(longestEdtRoundTrip < 1000, "EDT stalled during animation");
            ui(() -> {
                input(login, "emailField", "photo@example.com");
                input(login, "passwordField", "secret123");
            });
            click(login, "loginButton");
            idle();
            ui(() -> {
                check(
                        field(frame, "currentUser") != null && !((JPanel) login).isShowing(),
                        "Valid login failed");
                check(
                        !((Timer) field(loginPhoto, "timer")).isRunning()
                                && !((Timer) field(registerPhoto, "timer")).isRunning(),
                        "Timers still active after login");
                frame.dispose();
            });
            System.out.println(
                    "PASS: auth layout 1366x768, classpath photos/cache, scroll,"
                        + " registration/validation, login, four-photo loop, stationary form,"
                        + " stopped hidden timers; max EDT round-trip="
                            + longestEdtRoundTrip
                            + "ms; screenshots="
                            + screenshots);
            System.exit(0);
        } catch (Throwable error) {
            error.printStackTrace();
            if (frame != null) frame.dispose();
            System.exit(1);
        }
    }
}
