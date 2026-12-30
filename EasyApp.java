/////////////////////////
// Hi students,
// DO NOT MESS AROUND WITH THIS FILE
// Please :)
/////////////////////////

/////////////////////////
// Easy App for Java
// Version 1.0.0
// Created by Joe Mazzone
// Documentation: https://easy-app.joemazzone.net/
/////////////////////////

/////////////////////////
// This class was developed for students to easily create full apps and
// games with Java.  It features widgets like buttons and text boxes, and a
// drawing canvas that works just like Easy Draw.
//
// Your app is a web page.  Easy App serves it from your computer while your
// program is running, so clicks, typing, and key presses reach your handlers.
//
// Put EasyApp.java in the same folder as your program and use it like this:
//
//     public class Main {
//         public static void main(String[] args) {
//             EasyApp.loadApp("My App");
//
//             EasyApp.Label message = new EasyApp.Label("Hello!");
//             new EasyApp.Button("Click me", () -> message.setText("You clicked!"));
//
//             EasyApp.end();
//         }
//     }
//
// Requires Java 17 or newer.
/////////////////////////

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Easy App - Classes and methods to easily create apps and games.
 *
 * Widgets: Label, Button, TextBox, TextArea, CheckBox, RadioButtons, Dropdown, ListBox, Slider, Frame, Canvas
 *
 * Canvas shapes (the same as Easy Draw): Rectangle, RegPolygon, Polygon, Line, Arc, Circle, Oval, Text, Image
 *
 * Methods: loadApp(), end(), close(), setTitle(), setAppColor(), setAppAlign(), setAppPadding(), setAppSpacing(),
 * appEventSetup(), openImage(), rgbConvert()
 *
 * Timers: after(), every()
 *
 * Dialogs and files: showMessage(), showWarning(), showError(), askYesNo(), askOkCancel(), askChoice(),
 * askText(), askInteger(), askDouble(), askFile(), saveFile()
 *
 * Easy Draw methods, for the newest canvas: setCanvasColor(), canvasEventSetup(), saveCanvas()
 */
public final class EasyApp {

    public static final String VERSION = "1.0.0";
    public static final String HTML_FILE = "index.html";

    private EasyApp() {
    }

    static {
        System.out.println("Welcome to Easy App! -- version " + VERSION + " -- https://easy-app.joemazzone.net/");
    }

    /** Thrown when Easy App is not used properly. */
    public static class EasyAppException extends RuntimeException {
        public EasyAppException(String message) {
            super(message);
        }
    }

    /** The code that runs when an event happens. Usually written as a lambda: {@code event -> { ... }} */
    @FunctionalInterface
    public interface EventHandler {
        void handle(Event event);
    }

    // --- Internal state ---
    // Everything below is shared between your program and the little web server
    // that talks to the browser, so it is guarded by LOCK.

    private static final Object LOCK = new Object();
    private static final String RUN_ID = String.valueOf(System.currentTimeMillis());
    private static final Map<Integer, Widget> WIDGETS = new LinkedHashMap<>();   // in the order they were made
    private static final Map<Integer, Shape> SHAPES = new LinkedHashMap<>();     // every shape on every canvas
    private static final Map<Integer, String> IMAGES = new LinkedHashMap<>();    // image ID -> src
    private static final Map<Object, ImageFile> IMAGE_CACHE = new LinkedHashMap<>();
    private static final List<Binding> APP_EVENTS = new ArrayList<>();
    private static final Set<BlockingQueue<Object>> CLIENTS = new HashSet<>();    // one per browser tab
    private static final Map<Integer, Map<String, Object>> WAITING = new LinkedHashMap<>();  // dialogs and saves the browser must answer
    private static final Map<Integer, BlockingQueue<Map<?, ?>>> ANSWERS = new LinkedHashMap<>();
    private static final List<Object> DOWNLOADS = new ArrayList<>();             // files to save once a tab is open
    private static volatile boolean loaded = false;
    private static volatile boolean stopped = false;
    private static boolean connectedBefore = false;
    private static long lastSeen = 0;
    private static String title = "Easy App";
    private static String appColor = "white";
    private static String appAlign = "center";
    private static double appPadding = 20;
    private static double appSpacing = 10;
    private static int focusId = -1;
    private static int nextId = 0;
    private static HttpServer server = null;
    private static int port = -1;
    private static Path outDir = Paths.get("").toAbsolutePath();

    // Handlers and timers take turns on one thread.
    private static final Object WAKE = new Object();
    private static final List<Job> JOBS = new ArrayList<>();
    private static final PriorityQueue<Timer> TIMERS = new PriorityQueue<>();
    private static boolean timersOn = false;     // timers wait until your program reaches end()
    private static Thread worker = null;

    // --- App methods ---

    /** Starts Easy App. Must be called before making any widgets. */
    public static void loadApp() {
        loadApp("Easy App");
    }

    /** Starts Easy App with the name to show on the browser tab. */
    public static void loadApp(String title) {
        loadApp(title, "white");
    }

    /** Starts Easy App with a title and the background color of the page. */
    public static void loadApp(String title, String backgroundColor) {
        loadApp(title, backgroundColor, 8800, true);
    }

    /**
     * Starts Easy App with a title and the background color of the page.
     * Use port to pick the local web server port and set openBrowser to false
     * if you want to open the page yourself.
     */
    public static void loadApp(String title, String backgroundColor, int port, boolean openBrowser) {
        synchronized (LOCK) {
            boolean first = !loaded;
            loaded = true;
            EasyApp.title = String.valueOf(title);
            appColor = checkColor(backgroundColor == null ? "white" : backgroundColor, "backgroundColor");
            WIDGETS.clear();
            SHAPES.clear();
            APP_EVENTS.clear();
            broadcast(map("type", "scene", "scene", snapshot(false)));
            if (first) {
                worker = new Thread(EasyApp::work, "EasyApp-handlers");
                worker.setDaemon(true);
                worker.start();
                Runtime.getRuntime().addShutdownHook(new Thread(EasyApp::writeHtml));
            }
        }
        startServer(port);
        writeHtml();
        if (server != null) {
            System.out.println("Your app is at " + liveUrl());
            if (openBrowser) {
                Thread opener = new Thread(EasyApp::openBrowser, "EasyApp-browser");
                opener.setDaemon(true);
                opener.start();
            }
        }
    }

    /** Used to change the name shown on the browser tab. */
    public static void setTitle(String title) {
        requireApp();
        EasyApp.title = String.valueOf(title);
        appChanged();
    }

    /** Used to set the background color of the whole page. */
    public static void setAppColor(String color) {
        requireApp();
        appColor = checkColor(color, "color");
        appChanged();
    }

    /** Used to set the background color of the whole page with RGB values. */
    public static void setAppColor(int red, int green, int blue) {
        setAppColor(rgbConvert(red, green, blue));
    }

    /** Where widgets sit on the page: "left", "center", "right", or "stretch". Default is "center". */
    public static void setAppAlign(String align) {
        requireApp();
        appAlign = checkAlign(align);
        appChanged();
    }

    /** The space around the edge of the page in pixels. Default is 20. Use 0 to let a canvas touch the edges. */
    public static void setAppPadding(double padding) {
        requireApp();
        appPadding = checkSize(padding, "padding");
        appChanged();
    }

    /** The space between widgets in pixels. Default is 10. */
    public static void setAppSpacing(double spacing) {
        requireApp();
        appSpacing = checkSize(spacing, "spacing");
        appChanged();
    }

    private static void appChanged() {
        synchronized (LOCK) {
            broadcast(map("type", "app", "app", appMap()));
        }
    }

    /** Used to setup an event for the whole app, like a key press that works anywhere. */
    public static void appEventSetup(String event, EventHandler handler) {
        requireApp();
        Binding binding = new Binding(parseEvent(event), checkHandler(handler));
        synchronized (LOCK) {
            APP_EVENTS.add(binding);
            appChanged();
        }
    }

    /** Used to setup an event for the whole app, with a handler that does not need the event. */
    public static void appEventSetup(String event, Runnable handler) {
        appEventSetup(event, withoutEvent(handler));
    }

    /**
     * Every Easy App program must end with this method call.
     * Keeps your program running so the browser can send it events, and starts your timers.
     * Closing the browser tab (or pressing Ctrl+C) ends the program.
     */
    public static void end() {
        end(false);
    }

    /** Same as end(). Set printHtml to true to print the finished page's HTML code. */
    public static void end(boolean printHtml) {
        requireApp();
        writeHtml();
        if (printHtml) {
            synchronized (LOCK) {
                System.out.println(buildHtml(false));
            }
        }
        synchronized (WAKE) {
            timersOn = true;
            WAKE.notifyAll();
        }
        if (server == null) {
            return;
        }
        System.out.println("Close your Easy App browser tab or press Ctrl+C to stop your program.");
        while (!stopped && !tabClosed()) {
            sleep(200);
        }
        if (stopped) {
            sleep(300);     // Let the browser show any last changes.
        }
        writeHtml();
    }

    /** Used to stop the app from inside a handler, like for a Quit button. */
    public static void close() {
        stopped = true;
    }

    /** Used to convert an RGB color value to hex. */
    public static String rgbConvert(int red, int green, int blue) {
        for (int value : new int[] {red, green, blue}) {
            if (value < 0 || value > 255) {
                throw new EasyAppException("RGB values must be positive numbers and cannot exceed 255.");
            }
        }
        return String.format("#%02x%02x%02x", red, green, blue);
    }

    // --- Timers ---

    /** Runs code later. Made by after() and every(). Use stop() to cancel it. */
    public static class Timer implements Comparable<Timer> {
        private static long made = 0;

        private final long nanos;
        private final Runnable handler;
        private final boolean repeat;
        private long due;
        private long order;
        private volatile boolean running = true;

        private Timer(int milliseconds, Runnable handler, boolean repeat) {
            requireApp();
            if (milliseconds < 0) {
                throw new EasyAppException("The time must be a number of milliseconds that is 0 or more, not " + milliseconds + ".");
            }
            withoutEvent(handler);
            this.nanos = Math.max(milliseconds, 1) * 1_000_000L;
            this.handler = handler;
            this.repeat = repeat;
            schedule(System.nanoTime() + nanos);
        }

        /** Used to cancel the timer. */
        public void stop() {
            running = false;
        }

        /** true until the timer is stopped or finished. */
        public boolean isRunning() {
            return running;
        }

        private void schedule(long time) {
            synchronized (WAKE) {
                due = time;
                order = ++made;
                TIMERS.add(this);
                WAKE.notifyAll();
            }
        }

        private void run() {
            if (!running) {
                return;
            }
            running = repeat;
            try {
                handler.run();
            } catch (RuntimeException | Error error) {
                if (repeat && !(error instanceof StopRequest)) {
                    running = false;
                    System.err.println("Easy App stopped a repeating timer because of this error:");
                }
                throw error;
            }
            if (running) {
                schedule(Math.max(due + nanos, System.nanoTime()));
            }
        }

        @Override
        public int compareTo(Timer other) {
            return due != other.due ? Long.signum(due - other.due) : Long.compare(order, other.order);
        }
    }

    /**
     * Used to run code once, after some time has passed. 1000 milliseconds is 1 second.
     * Timers start when your program reaches EasyApp.end().
     */
    public static Timer after(int milliseconds, Runnable handler) {
        return new Timer(milliseconds, handler, false);
    }

    /**
     * Used to run code over and over, like for an animation. 1000 milliseconds is 1 second.
     * Timers start when your program reaches EasyApp.end().
     */
    public static Timer every(int milliseconds, Runnable handler) {
        return new Timer(milliseconds, handler, true);
    }

    // --- Dialogs and files ---

    /** Shows a message. Your program waits until it is closed. */
    public static void showMessage(String text) {
        showMessage(text, "");
    }

    /** Shows a message with a title. Your program waits until it is closed. */
    public static void showMessage(String text, String title) {
        ask("message", text, title, List.of("OK"));
    }

    /** Shows a warning message. Your program waits until it is closed. */
    public static void showWarning(String text) {
        ask("warning", text, "Warning", List.of("OK"));
    }

    /** Shows an error message. Your program waits until it is closed. */
    public static void showError(String text) {
        ask("error", text, "Error", List.of("OK"));
    }

    /** Asks a question. Returns true for Yes and false for No. */
    public static boolean askYesNo(String text) {
        return "Yes".equals(ask("ask", text, "", List.of("Yes", "No")).get("button"));
    }

    /** Asks before doing something. Returns true for OK and false for Cancel. */
    public static boolean askOkCancel(String text) {
        return "OK".equals(ask("ask", text, "", List.of("OK", "Cancel")).get("button"));
    }

    /**
     * Asks a question with your own buttons, like askChoice("Save first?", "Yes", "No", "Cancel").
     * Returns the text of the button that was clicked, or null if the Escape key closed the dialog.
     */
    public static String askChoice(String text, String... choices) {
        if (choices.length == 0) {
            throw new EasyAppException("askChoice needs at least one button name, like askChoice(\"Save first?\", \"Yes\", \"No\").");
        }
        return (String) ask("ask", text, "", Arrays.asList(choices)).get("button");
    }

    /** Asks for some text. Returns null for Cancel. */
    public static String askText(String text) {
        return askText(text, "");
    }

    /** Asks for some text. value is what the box starts with. Returns null for Cancel. */
    public static String askText(String text, String value) {
        Map<?, ?> answer = ask("ask", text, "", List.of("OK", "Cancel"), "input", "text", "value", value);
        return "OK".equals(answer.get("button")) ? String.valueOf(answer.get("value")) : null;
    }

    /** Asks for a whole number. Returns null for Cancel, so keep it in an Integer to check. */
    public static Integer askInteger(String text) {
        return askInteger(text, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    /** Asks for a whole number from min to max. Returns null for Cancel, so keep it in an Integer to check. */
    public static Integer askInteger(String text, int min, int max) {
        Map<?, ?> answer = ask("ask", text, "", List.of("OK", "Cancel"), "input", "integer", "min", min, "max", max);
        return "OK".equals(answer.get("button")) ? Integer.valueOf(String.valueOf(answer.get("value"))) : null;
    }

    /** Asks for a number that can have a decimal. Returns null for Cancel, so keep it in a Double to check. */
    public static Double askDouble(String text) {
        Map<?, ?> answer = ask("ask", text, "", List.of("OK", "Cancel"), "input", "float");
        return "OK".equals(answer.get("button")) ? Double.valueOf(String.valueOf(answer.get("value"))) : null;
    }

    /** Asks for a number from min to max that can have a decimal. Returns null for Cancel. */
    public static Double askDouble(String text, double min, double max) {
        Map<?, ?> answer = ask("ask", text, "", List.of("OK", "Cancel"), "input", "float", "min", round(min), "max", round(max));
        return "OK".equals(answer.get("button")) ? Double.valueOf(String.valueOf(answer.get("value"))) : null;
    }

    /**
     * Asks for a file to open. Returns null for Cancel.
     * File types can limit the choices, like askFile(".txt", ".csv").
     */
    public static OpenedFile askFile(String... fileTypes) {
        Map<?, ?> answer = ask("ask", "Choose a file.", "", List.of("Open", "Cancel"),
            "input", "file", "accept", String.join(",", fileTypes));
        if (!"Open".equals(answer.get("button"))) {
            return null;
        }
        return new OpenedFile(String.valueOf(answer.get("name")), Base64.getDecoder().decode(String.valueOf(answer.get("data"))));
    }

    /** Saves text to a file in the browser's Downloads folder. */
    public static void saveFile(String name, String contents) {
        requireApp();
        Object message = map("type", "download", "name", name,
            "data", Base64.getEncoder().encodeToString(contents.getBytes(StandardCharsets.UTF_8)));
        synchronized (LOCK) {
            if (CLIENTS.isEmpty()) {
                DOWNLOADS.add(message);
            } else {
                CLIENTS.iterator().next().add(message);
            }
        }
    }

    /** A file chosen with askFile(). */
    public static class OpenedFile {
        private final String name;
        private final byte[] data;

        private OpenedFile(String name, byte[] data) {
            this.name = name;
            this.data = data;
        }

        /** The file's name. */
        public String getName() {
            return name;
        }

        /** The words in the file. */
        public String getText() {
            String text = new String(data, StandardCharsets.UTF_8);
            return (text.startsWith("\uFEFF") ? text.substring(1) : text).replace("\r\n", "\n");
        }

        /** Everything in the file. Used for files that are not text. */
        public byte[] getData() {
            return data.clone();
        }
    }

    // --- Images ---

    /**
     * Used to open an image for Easy App to use.
     * filename can be a file in the folder your program runs from or a public image link
     * that starts with http:// or https://.
     */
    public static ImageFile openImage(String filename) {
        String key = isUrl(filename) ? filename.trim() : findFile(filename).toAbsolutePath().toString();
        requireApp();
        synchronized (LOCK) {
            if (!IMAGE_CACHE.containsKey(key)) {
                ImageFile image = new ImageFile(isUrl(filename) ? key : filename);
                IMAGE_CACHE.put(key, image);
                IMAGES.put(image.id, image.src);
                broadcast(map("type", "image", "id", image.id, "src", image.src));
            }
            return IMAGE_CACHE.get(key);
        }
    }

    /** Used to open an image chosen with askFile(). */
    public static ImageFile openImage(OpenedFile file) {
        requireApp();
        synchronized (LOCK) {
            if (!IMAGE_CACHE.containsKey(file)) {
                ImageFile image = new ImageFile(file);
                IMAGE_CACHE.put(file, image);
                IMAGES.put(image.id, image.src);
                broadcast(map("type", "image", "id", image.id, "src", image.src));
            }
            return IMAGE_CACHE.get(file);
        }
    }

    /** An image opened with openImage(). Give it to an Image, Label, or Button. */
    public static class ImageFile {
        private static final Map<String, String> TYPES = Map.of(
            ".png", "image/png", ".gif", "image/gif", ".jpg", "image/jpeg", ".jpeg", "image/jpeg",
            ".webp", "image/webp", ".bmp", "image/bmp", ".svg", "image/svg+xml");
        private static final int MAX_DOWNLOAD = 10 * 1024 * 1024;

        private final String filename;
        private final int id;
        private final String src;

        private ImageFile(String filename) {
            this.filename = filename;
            this.id = newId();
            if (isUrl(filename)) {
                // The browser loads internet images itself, straight from the link.
                this.src = filename.trim();
                return;
            }
            Path path = findFile(filename);
            String mime = TYPES.get(extension(path.toString()));
            if (mime == null) {
                throw new EasyAppException("Easy App can open .png, .gif, .jpg, .webp, .bmp, and .svg images, not \"" + filename + "\".");
            }
            try {
                this.src = "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(path));
            } catch (IOException error) {
                throw new EasyAppException("Could not read the image file \"" + filename + "\".");
            }
        }

        private ImageFile(OpenedFile file) {
            this.filename = file.getName();
            this.id = newId();
            String mime = TYPES.get(extension(filename));
            if (mime == null) {
                throw new EasyAppException("Easy App can open .png, .gif, .jpg, .webp, .bmp, and .svg images, not \"" + filename + "\".");
            }
            this.src = "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(file.data);
        }

        /** The file name or link this image was opened from. */
        public String getFilename() {
            return filename;
        }

        /** Downloads an internet image, for saving PNGs when the image's site blocks the browser. */
        private static Object[] download(String url) {
            byte[] data;
            String contentType;
            try {
                HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();
                HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "Mozilla/5.0 (Easy App for Java " + VERSION + ")")
                    .build();
                HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
                try (InputStream body = response.body()) {
                    data = body.readNBytes(MAX_DOWNLOAD + 1);
                }
                if (response.statusCode() >= 400) {
                    throw new IOException("status " + response.statusCode());
                }
                contentType = response.headers().firstValue("Content-Type").orElse("")
                    .split(";")[0].trim().toLowerCase(Locale.ROOT);
            } catch (IOException | IllegalArgumentException error) {
                throw new EasyAppException("Could not download the image at \"" + url + "\" (" + error.getMessage() + "). "
                    + "Check that the link is correct and opens the image in your browser.");
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new EasyAppException("Downloading the image at \"" + url + "\" was interrupted.");
            }
            if (data.length > MAX_DOWNLOAD) {
                throw new EasyAppException("The image at \"" + url + "\" is bigger than 10 MB. Try a smaller image.");
            }
            if (TYPES.containsValue(contentType)) {
                return new Object[] {data, contentType};
            }
            String sniffed = sniffImageType(data);
            if (sniffed != null) {
                return new Object[] {data, sniffed};
            }
            String fromExtension = TYPES.get(extension(URI.create(url).getPath()));
            if (fromExtension != null && !contentType.startsWith("text/")) {
                return new Object[] {data, fromExtension};
            }
            throw new EasyAppException("The link \"" + url + "\" is not a .png, .gif, .jpg, .webp, .bmp, or .svg image. "
                + "Make sure you copy the image's address, not the web page's address.");
        }
    }

    /**
     * Information about an event. Easy App passes one to your event handler.
     *
     * x, y - The mouse position on the canvas or widget, in pixels.
     * xRoot, yRoot - The mouse position on the screen, in pixels.
     * character - The character typed (keyboard events only).
     * keysym - The key symbol, like "a", "Up", or "space" (keyboard events only).
     * keycode - The key code (keyboard events only).
     * num - The mouse button number (mouse button events only).
     * delta - How far the mouse wheel moved (mouse wheel events only).
     * type - The event type, like "ButtonPress" or "KeyPress".
     * widget - The widget or shape the event happened to. null for app events.
     */
    public static class Event {
        private static final Map<String, String> TYPE_NAMES = Map.ofEntries(
            Map.entry("down", "ButtonPress"), Map.entry("double", "ButtonPress"), Map.entry("triple", "ButtonPress"),
            Map.entry("up", "ButtonRelease"), Map.entry("move", "Motion"), Map.entry("keydown", "KeyPress"),
            Map.entry("keyup", "KeyRelease"), Map.entry("enter", "Enter"), Map.entry("leave", "Leave"),
            Map.entry("focusin", "FocusIn"), Map.entry("focusout", "FocusOut"), Map.entry("wheel", "MouseWheel"),
            Map.entry("click", "Click"), Map.entry("change", "Change"));

        public final String type;
        public final int x;
        public final int y;
        public final int xRoot;
        public final int yRoot;
        public final String character;
        public final String keysym;
        public final int keycode;
        public final int num;
        public final int delta;
        public final Object widget;

        private Event(Map<String, Object> spec, Map<?, ?> data, Object widget) {
            this.widget = widget;
            type = TYPE_NAMES.getOrDefault((String) spec.get("t"), "");
            x = intValue(data.get("x"));
            y = intValue(data.get("y"));
            xRoot = intValue(data.get("x_root"));
            yRoot = intValue(data.get("y_root"));
            character = data.get("char") instanceof String ? (String) data.get("char") : "";
            keysym = data.get("keysym") instanceof String ? (String) data.get("keysym") : "??";
            keycode = intValue(data.get("keycode"));
            num = intValue(data.get("num"));
            delta = intValue(data.get("delta"));
        }

        @Override
        public String toString() {
            return "<Event " + type + " x=" + x + " y=" + y + ">";
        }
    }

    // --- Widgets ---

    /**
     * The parent class of every Easy App widget.
     *
     * Widgets stack from top to bottom in the order they are made.
     * Use setGrid(row, column) to put them in a grid instead.
     *
     * Methods
     * -------
     * setGrid() - Puts the widget in a row and column, starting at 0.
     * setAlign() - "left", "center", "right", or "stretch" to fill the space.
     * setVisible() / isVisible() - Show or hide the widget.
     * setWidth(), setHeight() - The size of the widget in pixels.
     * setBorderColor(), setBorderWidth() - The border around the widget.
     * eventSetup() - Used to bind an event and handler to the instance.
     * focus() - Used to put the keyboard in the widget.
     * erase() - Used to remove the instance from the app.
     * toString() - Used to print information about an instance.
     */
    public abstract static class Widget {
        private final int id;
        private final String typeName;
        private final String kind;
        private final List<Binding> events = new ArrayList<>();
        private boolean ready = false;
        private boolean erased = false;
        private int rev = 0;
        private Frame frame = null;
        private int order;
        private int row = -1;
        private int column = -1;
        private int rowSpan = 1;
        private int columnSpan = 1;
        private String align = null;
        private boolean visible = true;
        private double width = -1;
        private double height = -1;
        private String borderColor = null;
        private double borderWidth = 0;

        Widget(String typeName, String kind) {
            requireApp();
            this.id = newId();
            this.order = id;
            this.typeName = typeName;
            this.kind = kind;
        }

        /** The kind of widget, like "Button". */
        public String getType() {
            return typeName;
        }

        /** The widget's ID number. */
        public int getId() {
            return id;
        }

        /** Puts the widget in the grid. Rows and columns start at 0. */
        public void setGrid(int row, int column) {
            setGrid(row, column, 1, 1);
        }

        /** Puts the widget in the grid and lets it cover more than one row or column. */
        public void setGrid(int row, int column, int rowSpan, int columnSpan) {
            if (row < 0 || column < 0) {
                throw new EasyAppException("The row and column must be 0 or more.");
            }
            if (rowSpan < 1 || columnSpan < 1) {
                throw new EasyAppException("The rowSpan and columnSpan must be 1 or more.");
            }
            this.row = row;
            this.column = column;
            this.rowSpan = rowSpan;
            this.columnSpan = columnSpan;
            changed();
        }

        /** The widget's row in the grid, or -1 if it is not in the grid. */
        public int getRow() {
            return row;
        }

        /** The widget's column in the grid, or -1 if it is not in the grid. */
        public int getColumn() {
            return column;
        }

        /** The Frame the widget is in, or null. Use the frame's add() method to put a widget in it. */
        public Frame getFrame() {
            return frame;
        }

        public String getAlign() {
            return align;
        }

        /** "left", "center", "right", or "stretch". Default is the app's or frame's align. */
        public void setAlign(String align) {
            this.align = align == null ? null : checkAlign(align);
            changed();
        }

        public boolean isVisible() {
            return visible;
        }

        /** true = Widget can be seen. false = Widget cannot be seen. */
        public void setVisible(boolean visible) {
            this.visible = visible;
            changed();
        }

        /** The width that was set, or -1 if the widget picks its own. */
        public double getWidth() {
            return width;
        }

        /** The width of the widget in pixels. */
        public void setWidth(double width) {
            this.width = checkSize(width, "width");
            changed();
        }

        /** The height that was set, or -1 if the widget picks its own. */
        public double getHeight() {
            return height;
        }

        /** The height of the widget in pixels. */
        public void setHeight(double height) {
            this.height = checkSize(height, "height");
            changed();
        }

        public String getBorderColor() {
            return borderColor;
        }

        /** Color of the border. Use null for no border. */
        public void setBorderColor(String borderColor) {
            this.borderColor = borderColor == null ? null : checkColor(borderColor, "borderColor");
            changed();
        }

        public void setBorderColor(int red, int green, int blue) {
            setBorderColor(rgbConvert(red, green, blue));
        }

        public double getBorderWidth() {
            return borderWidth;
        }

        /** Size of the border in pixels. */
        public void setBorderWidth(double borderWidth) {
            this.borderWidth = checkSize(borderWidth, "borderWidth");
            changed();
        }

        /** Used to bind an event and handler to the instance. */
        public void eventSetup(String event, EventHandler handler) {
            Binding binding = new Binding(parseEvent(event), checkHandler(handler));
            synchronized (LOCK) {
                events.add(binding);
                changed();
            }
        }

        /** Used to bind an event to a handler that does not need the event. */
        public void eventSetup(String event, Runnable handler) {
            eventSetup(event, withoutEvent(handler));
        }

        /** Used to put the keyboard in the widget, so the person can start typing. */
        public void focus() {
            synchronized (LOCK) {
                focusId = id;
                broadcast(map("type", "focus", "id", id));
            }
        }

        /** Used to remove the instance from the app. */
        public void erase() {
            synchronized (LOCK) {
                if (erased) {
                    return;
                }
                erased = true;
                ready = false;
                WIDGETS.remove(id);
                broadcast(map("type", "remove", "id", id));
            }
        }

        /** Used to print information about an instance. */
        @Override
        public String toString() {
            return "Object: " + typeName + "\t ID: " + id;
        }

        // Everything below is used internally by Easy App.

        /** Adds the finished widget to the app. */
        void show() {
            synchronized (LOCK) {
                ready = true;
                WIDGETS.put(id, this);
                changed();
            }
        }

        void changed() {
            synchronized (LOCK) {
                if (ready && !erased) {
                    broadcast(map("type", "widget", "widget", toMap()));
                }
            }
        }

        /** Used when your program changes something the person can change too. */
        void valueChanged() {
            synchronized (LOCK) {
                rev++;
                changed();
            }
        }

        Map<String, Object> toMap() {
            boolean inGrid = row >= 0;
            Map<String, Object> widget = map("id", id, "kind", kind, "parent", frame == null ? 0 : frame.getId(), "order", order, "rev", rev,
                "row", inGrid ? row : null, "column", inGrid ? column : null, "rowSpan", rowSpan, "columnSpan", columnSpan,
                "align", align, "visible", visible, "enabled", true,
                "width", width < 0 ? null : round(width), "height", height < 0 ? null : round(height),
                "events", specs(events));
            Map<String, Object> style = map("color", null, "background", null, "font", null, "size", null,
                "bold", false, "italic", false, "underline", false, "borderColor", cssColor(borderColor),
                "borderWidth", round(EasyApp.borderWidth(borderColor, borderWidth)));
            widget.put("style", style);
            details(widget, style);
            return widget;
        }

        void details(Map<String, Object> widget, Map<String, Object> style) {
        }
    }

    /** A widget with colors and a font. */
    public abstract static class StyledWidget extends Widget {
        private String textColor = null;
        private String backgroundColor = null;
        private String font = null;
        private double size = -1;
        private boolean bold = false;
        private boolean italic = false;
        private boolean underline = false;

        StyledWidget(String typeName, String kind) {
            super(typeName, kind);
        }

        public String getTextColor() {
            return textColor;
        }

        /** The color of the words. Without one, Easy App picks a color that is easy to read. */
        public void setTextColor(String textColor) {
            this.textColor = textColor == null ? null : checkColor(textColor, "textColor");
            changed();
        }

        public void setTextColor(int red, int green, int blue) {
            setTextColor(rgbConvert(red, green, blue));
        }

        public String getBackgroundColor() {
            return backgroundColor;
        }

        /** The color behind the words. */
        public void setBackgroundColor(String backgroundColor) {
            this.backgroundColor = backgroundColor == null ? null : checkColor(backgroundColor, "backgroundColor");
            changed();
        }

        public void setBackgroundColor(int red, int green, int blue) {
            setBackgroundColor(rgbConvert(red, green, blue));
        }

        public String getFont() {
            return font;
        }

        /** The font family. Font must be installed on the machine to be used. */
        public void setFont(String font) {
            this.font = font;
            changed();
        }

        /** The font size that was set, or -1 for the normal size. */
        public double getSize() {
            return size;
        }

        /** The font size of the words. */
        public void setSize(double size) {
            this.size = checkSize(size, "size");
            changed();
        }

        public boolean isBold() {
            return bold;
        }

        public void setBold(boolean bold) {
            this.bold = bold;
            changed();
        }

        public boolean isItalic() {
            return italic;
        }

        public void setItalic(boolean italic) {
            this.italic = italic;
            changed();
        }

        public boolean isUnderline() {
            return underline;
        }

        public void setUnderline(boolean underline) {
            this.underline = underline;
            changed();
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            style.put("color", textColor == null ? null : cssColor(textColor));
            style.put("background", backgroundColor == null ? null : cssColor(backgroundColor));
            style.put("font", font);
            style.put("size", size < 0 ? null : round(size));
            style.put("bold", bold);
            style.put("italic", italic);
            style.put("underline", underline);
        }
    }

    /** Shows text or a picture. Use "\n" in the text for a new line. */
    public static class Label extends StyledWidget {
        private String text;
        private ImageFile image = null;

        public Label() {
            this("");
        }

        public Label(String text) {
            super("Label", "label");
            this.text = String.valueOf(text);
            show();
        }

        /** Shows a picture. Use setWidth() or setHeight() to resize it. */
        public Label(ImageFile image) {
            super("Label", "label");
            this.text = "";
            this.image = image;
            show();
        }

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = String.valueOf(text);
            changed();
        }

        public ImageFile getImage() {
            return image;
        }

        /** Changes the picture. Use null for no picture. */
        public void setImage(ImageFile image) {
            this.image = image;
            changed();
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            super.details(widget, style);
            widget.put("text", text);
            widget.put("image", image == null ? null : image.id);
        }
    }

    /** A widget a person can use. Its handler runs every time they do. */
    public abstract static class Control extends StyledWidget {
        private EventHandler handler = null;
        private boolean enabled = true;

        Control(String typeName, String kind) {
            super(typeName, kind);
        }

        /** The code to run when a person uses the widget. */
        public void setHandler(EventHandler handler) {
            synchronized (LOCK) {
                this.handler = checkHandler(handler);
            }
        }

        /** The code to run when a person uses the widget, if it does not need the event. */
        public void setHandler(Runnable handler) {
            setHandler(withoutEvent(handler));
        }

        public boolean isEnabled() {
            return enabled;
        }

        /** false = Widget is gray and cannot be used. */
        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
            changed();
        }

        /** Stores what the person did in the browser. Returns false if it does not make sense. */
        abstract boolean use(Object value);

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            super.details(widget, style);
            widget.put("enabled", enabled);
        }
    }

    /** A button to click. */
    public static class Button extends Control {
        private String text;
        private ImageFile image = null;

        public Button(String text) {
            super("Button", "button");
            this.text = String.valueOf(text);
            show();
        }

        /** A button and the code to run when it is clicked, like {@code () -> addOne()}. */
        public Button(String text, Runnable handler) {
            this(text, withoutEvent(handler));
        }

        /** A button and the code to run when it is clicked, like {@code event -> addOne(event)}. */
        public Button(String text, EventHandler handler) {
            this(text);
            setHandler(handler);
        }

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = String.valueOf(text);
            changed();
        }

        public ImageFile getImage() {
            return image;
        }

        /** Puts a picture on the button. Use setWidth() or setHeight() to resize it. */
        public void setImage(ImageFile image) {
            this.image = image;
            changed();
        }

        @Override
        boolean use(Object value) {
            return true;
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            super.details(widget, style);
            widget.put("text", text);
            widget.put("image", image == null ? null : image.id);
        }
    }

    /** A widget to type in. */
    public abstract static class TypingWidget extends Control {
        String text;
        private String placeholder = "";

        TypingWidget(String typeName, String kind, String text) {
            super(typeName, kind);
            this.text = text;
        }

        /** The text in the box. Use Integer.parseInt() or Double.parseDouble() to get a number from it. */
        public String getText() {
            synchronized (LOCK) {
                return text;
            }
        }

        public void setText(String text) {
            synchronized (LOCK) {
                this.text = String.valueOf(text);
                valueChanged();
            }
        }

        /** Used to empty the box. */
        public void clear() {
            setText("");
        }

        public String getPlaceholder() {
            return placeholder;
        }

        /** A gray hint that shows while the box is empty. */
        public void setPlaceholder(String placeholder) {
            this.placeholder = String.valueOf(placeholder);
            changed();
        }

        @Override
        boolean use(Object value) {
            text = String.valueOf(value);
            return true;
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            super.details(widget, style);
            widget.put("value", text);
            widget.put("placeholder", placeholder);
        }
    }

    /** A box to type one line of text in. */
    public static class TextBox extends TypingWidget {
        private boolean password = false;

        public TextBox() {
            this("");
        }

        public TextBox(String text) {
            super("TextBox", "textbox", String.valueOf(text));
            show();
        }

        public boolean isPassword() {
            return password;
        }

        /** true = Hide what is typed. */
        public void setPassword(boolean password) {
            this.password = password;
            changed();
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            super.details(widget, style);
            widget.put("password", password);
        }
    }

    /** A box to type many lines of text in. */
    public static class TextArea extends TypingWidget {
        public TextArea() {
            this("");
        }

        public TextArea(String text) {
            super("TextArea", "textarea", String.valueOf(text));
            show();
        }

        /** Used to add text to the end, like for a log. Start or end it with "\n" for a new line. */
        public void append(String more) {
            synchronized (LOCK) {
                setText(text + more);
            }
        }
    }

    /** A box to check or uncheck. */
    public static class CheckBox extends Control {
        private String text;
        private boolean checked = false;

        public CheckBox(String text) {
            super("CheckBox", "checkbox");
            this.text = String.valueOf(text);
            show();
        }

        public String getText() {
            return text;
        }

        /** The words next to the box. */
        public void setText(String text) {
            this.text = String.valueOf(text);
            changed();
        }

        public boolean isChecked() {
            synchronized (LOCK) {
                return checked;
            }
        }

        public void setChecked(boolean checked) {
            synchronized (LOCK) {
                this.checked = checked;
                valueChanged();
            }
        }

        @Override
        boolean use(Object value) {
            checked = Boolean.TRUE.equals(value);
            return true;
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            super.details(widget, style);
            widget.put("text", text);
            widget.put("value", checked);
        }
    }

    /** A widget with a list to pick from. */
    public abstract static class ChoiceWidget extends Control {
        final List<String> items;
        int index = -1;

        ChoiceWidget(String typeName, String kind, String[] items) {
            super(typeName, kind);
            this.items = new ArrayList<>(Arrays.asList(items));
        }

        /** The text of the selected choice, or null if nothing is selected. */
        public String getSelected() {
            synchronized (LOCK) {
                return index < 0 ? null : items.get(index);
            }
        }

        /** The position of the selected choice, starting at 0. -1 if nothing is selected. */
        public int getSelectedIndex() {
            synchronized (LOCK) {
                return index;
            }
        }

        /** Selects a choice. Use null to select nothing. */
        public void setSelected(String item) {
            synchronized (LOCK) {
                if (item != null && !items.contains(item)) {
                    throw new EasyAppException("\"" + item + "\" is not one of the choices in this " + getType() + ".");
                }
                index = item == null ? -1 : items.indexOf(item);
                valueChanged();
            }
        }

        /** Swaps in a new list of choices. */
        void replaceItems(List<String> newItems) {
            synchronized (LOCK) {
                String selected = getSelected();
                List<String> copy = new ArrayList<>(newItems);
                items.clear();
                items.addAll(copy);
                index = selected == null ? -1 : items.indexOf(selected);
                valueChanged();
            }
        }

        @Override
        boolean use(Object value) {
            int picked = value instanceof Number ? ((Number) value).intValue() : -1;
            if (picked < 0 || picked >= items.size()) {
                return false;
            }
            index = picked;
            return true;
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            super.details(widget, style);
            widget.put("options", new ArrayList<>(items));
            widget.put("value", index);
        }
    }

    /** A group of buttons where only one can be picked. */
    public static class RadioButtons extends ChoiceWidget {
        public RadioButtons(String... options) {
            super("RadioButtons", "radios", options);
            show();
        }

        public String[] getOptions() {
            synchronized (LOCK) {
                return items.toArray(new String[0]);
            }
        }

        public void setOptions(String... options) {
            replaceItems(Arrays.asList(options));
        }
    }

    /** A menu that opens to show a list of choices. */
    public static class Dropdown extends ChoiceWidget {
        private String placeholder = "Choose...";

        public Dropdown(String... options) {
            super("Dropdown", "dropdown", options);
            show();
        }

        public String[] getOptions() {
            synchronized (LOCK) {
                return items.toArray(new String[0]);
            }
        }

        public void setOptions(String... options) {
            replaceItems(Arrays.asList(options));
        }

        public String getPlaceholder() {
            return placeholder;
        }

        /** The words to show before a choice is picked. */
        public void setPlaceholder(String placeholder) {
            synchronized (LOCK) {
                this.placeholder = String.valueOf(placeholder);
                valueChanged();
            }
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            super.details(widget, style);
            widget.put("placeholder", placeholder);
        }
    }

    /** A list that shows many items at once. Clicking an item selects it. */
    public static class ListBox extends ChoiceWidget {
        public ListBox(String... items) {
            super("ListBox", "listbox", items);
            show();
        }

        /** Used to add an item to the end of the list. */
        public void add(String item) {
            synchronized (LOCK) {
                items.add(String.valueOf(item));
                valueChanged();
            }
        }

        /** The item at a position, starting at 0. */
        public String get(int position) {
            synchronized (LOCK) {
                return items.get(checkPosition(position));
            }
        }

        /** Used to change the item at a position, starting at 0. */
        public void set(int position, String item) {
            synchronized (LOCK) {
                items.set(checkPosition(position), String.valueOf(item));
                valueChanged();
            }
        }

        /** Used to remove the item at a position, starting at 0. Returns the item. */
        public String remove(int position) {
            synchronized (LOCK) {
                String item = items.remove(checkPosition(position));
                if (index == position) {
                    index = -1;
                } else if (index > position) {
                    index--;
                }
                valueChanged();
                return item;
            }
        }

        /** Used to remove the selected item. Returns the item, or null if nothing is selected. */
        public String removeSelected() {
            synchronized (LOCK) {
                return index < 0 ? null : remove(index);
            }
        }

        /** Used to remove every item. */
        public void clear() {
            replaceItems(List.of());
        }

        /** How many items are in the list. */
        public int size() {
            synchronized (LOCK) {
                return items.size();
            }
        }

        /** A copy of the items. */
        public ArrayList<String> getItems() {
            synchronized (LOCK) {
                return new ArrayList<>(items);
            }
        }

        /** Swaps in a new list of items. */
        public void setItems(List<String> items) {
            replaceItems(items);
        }

        private int checkPosition(int position) {
            if (position < 0 || position >= items.size()) {
                throw new EasyAppException("There is no item at position " + position + ". This ListBox has " + items.size() + " items.");
            }
            return position;
        }
    }

    /** A handle to slide between two numbers. */
    public static class Slider extends Control {
        private double start;
        private double end;
        private double value;
        private double step = 1;
        private boolean vertical = false;
        private boolean showValue = true;

        public Slider(double start, double end) {
            super("Slider", "slider");
            checkRange(start, end);
            this.start = start;
            this.end = end;
            this.value = start;
            show();
        }

        private static void checkRange(double start, double end) {
            if (!(start < end)) {
                throw new EasyAppException("A Slider's start must be smaller than its end.");
            }
        }

        public double getStart() {
            return start;
        }

        public double getEnd() {
            return end;
        }

        /** Changes the smallest and biggest numbers. */
        public void setRange(double start, double end) {
            checkRange(start, end);
            synchronized (LOCK) {
                this.start = start;
                this.end = end;
                setValue(value);
            }
        }

        /** The number the slider is on. Use (int) slider.getValue() for a whole number. */
        public double getValue() {
            synchronized (LOCK) {
                return value;
            }
        }

        public void setValue(double value) {
            synchronized (LOCK) {
                this.value = Math.max(start, Math.min(end, value));
                valueChanged();
            }
        }

        public double getStep() {
            return step;
        }

        /** How much the number changes at a time. */
        public void setStep(double step) {
            if (!(step > 0)) {
                throw new EasyAppException("step must be more than 0.");
            }
            synchronized (LOCK) {
                this.step = step;
                valueChanged();
            }
        }

        public boolean isVertical() {
            return vertical;
        }

        /** true = Slides up and down. */
        public void setVertical(boolean vertical) {
            this.vertical = vertical;
            changed();
        }

        /** false = Hide the number next to the slider. */
        public void setShowValue(boolean showValue) {
            this.showValue = showValue;
            changed();
        }

        @Override
        boolean use(Object newValue) {
            if (!(newValue instanceof Number)) {
                return false;
            }
            value = ((Number) newValue).doubleValue();
            return true;
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            super.details(widget, style);
            widget.putAll(map("start", round(start), "end", round(end), "value", round(value), "step", round(step),
                "vertical", vertical, "showValue", showValue));
        }
    }

    /**
     * A box that holds other widgets. Each frame has its own stack and grid.
     * Erasing or hiding a frame does the same to everything in it.
     */
    public static class Frame extends StyledWidget {
        private double padding = -1;
        private double spacing = 10;

        public Frame() {
            super("Frame", "frame");
            show();
        }

        /** Puts widgets in the frame, in the order they are added. */
        public void add(Widget... widgets) {
            synchronized (LOCK) {
                for (Widget widget : widgets) {
                    for (Frame outer = this; outer != null; outer = outer.getFrame()) {
                        if (outer == widget) {
                            throw new EasyAppException("A Frame cannot be inside itself.");
                        }
                    }
                    // Frames inside this one must reach the browser after it does.
                    widget.frame = this;
                    widget.order = newId();
                    widget.changed();
                }
            }
        }

        public double getSpacing() {
            return spacing;
        }

        /** The space between the widgets inside in pixels. Default is 10. */
        public void setSpacing(double spacing) {
            this.spacing = checkSize(spacing, "spacing");
            changed();
        }

        /** The space inside the frame's edge in pixels. Default is 10 with a border or background color, or else 0. */
        public void setPadding(double padding) {
            this.padding = checkSize(padding, "padding");
            changed();
        }

        /** Used to remove the frame and everything in it from the app. */
        @Override
        public void erase() {
            synchronized (LOCK) {
                for (Widget widget : new ArrayList<>(WIDGETS.values())) {
                    if (widget.getFrame() == this) {
                        widget.erase();
                    }
                }
                super.erase();
            }
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            super.details(widget, style);
            boolean edge = getBackgroundColor() != null || borderWidth(getBorderColor(), getBorderWidth()) > 0;
            widget.put("padding", padding >= 0 ? round(padding) : edge ? 10 : 0);
            widget.put("spacing", round(spacing));
        }
    }

    /**
     * A place to draw, animate, and make games. It works like Easy Draw's canvas, at any size.
     * New shapes go on the newest canvas. Use add() to move a shape to a different one.
     */
    public static class Canvas extends Widget {
        private final Map<Integer, Shape> shapes = new LinkedHashMap<>();   // drawing order, bottom to top
        private String color = "white";

        /** A canvas that is 600x600 pixels. */
        public Canvas() {
            this(600, 600);
        }

        public Canvas(double width, double height) {
            this(width, height, "white");
        }

        public Canvas(double width, double height, String color) {
            super("Canvas", "canvas");
            setWidth(width);
            setHeight(height);
            setColor(color);
            show();
        }

        /** Moves shapes to this canvas. */
        public void add(Shape... shapes) {
            synchronized (LOCK) {
                for (Shape shape : shapes) {
                    shape.moveTo(this);
                }
            }
        }

        @Override
        public void setWidth(double width) {
            if (!(width > 0)) {
                throw new EasyAppException("A Canvas's width must be more than 0.");
            }
            super.setWidth(width);
        }

        @Override
        public void setHeight(double height) {
            if (!(height > 0)) {
                throw new EasyAppException("A Canvas's height must be more than 0.");
            }
            super.setHeight(height);
        }

        public String getColor() {
            return color;
        }

        /** The background color of the canvas. */
        public void setColor(String color) {
            this.color = checkColor(color, "color");
            changed();
        }

        /** The background color of the canvas, with RGB values. */
        public void setColor(int red, int green, int blue) {
            setColor(rgbConvert(red, green, blue));
        }

        /** Used to erase every shape on the canvas. */
        public void clear() {
            synchronized (LOCK) {
                for (Shape shape : new ArrayList<>(shapes.values())) {
                    shape.erase();
                }
            }
        }

        /** Used to remove the canvas and its drawing from the app. */
        @Override
        public void erase() {
            synchronized (LOCK) {
                clear();
                super.erase();
            }
        }

        /**
         * Saves the canvas as a PNG file in the folder your program runs from.
         * The picture is created by the browser, so the app must be open in a browser tab.
         */
        public void save(String name) {
            name = name == null ? "" : name.trim();
            if (name.toLowerCase(Locale.ROOT).endsWith(".png")) {
                name = name.substring(0, name.length() - 4);
            }
            if (name.isEmpty()) {
                return;
            }
            synchronized (LOCK) {
                int token = newId();
                Map<String, Object> message = toMap();
                message.putAll(map("type", "save", "token", token, "name", name, "shapes", shapeMaps()));
                WAITING.put(token, message);
                broadcast(message);
                if (CLIENTS.isEmpty()) {
                    System.out.println("Saving " + name + ".png once your app is open in the browser...");
                }
            }
        }

        private List<Object> shapeMaps() {
            List<Object> list = new ArrayList<>();
            for (Shape shape : shapes.values()) {
                list.add(shape.toMap());
            }
            return list;
        }

        @Override
        void details(Map<String, Object> widget, Map<String, Object> style) {
            widget.put("color", cssColor(color));
        }
    }

    // --- Easy Draw methods ---
    // These let Easy Draw programs work here. They use the newest canvas.

    /** Used to set the background color of the newest canvas. */
    public static void setCanvasColor(String color) {
        newestCanvas().setColor(color);
    }

    /** Used to set the background color of the newest canvas with RGB values. */
    public static void setCanvasColor(int red, int green, int blue) {
        newestCanvas().setColor(red, green, blue);
    }

    /** Used to setup an event for the entire newest canvas and not just a drawing object. */
    public static void canvasEventSetup(String event, EventHandler handler) {
        newestCanvas().eventSetup(event, handler);
    }

    /** Saves the newest canvas as a PNG file. Asks for the file name. */
    public static void saveCanvas() {
        saveCanvas(askText("What would you like your picture's file name to be?"));
    }

    /** Saves the newest canvas as a PNG file in the folder your program runs from. */
    public static void saveCanvas(String name) {
        newestCanvas().save(name);
    }

    // --- Drawing Shapes ---
    // These work the same as Easy Draw's. They draw on the newest canvas.

    /**
     * The parent class of every Easy App drawing object.
     *
     * Methods
     * -------
     * toString() - Used to print information about an instance.
     * rotate() - Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
     * erase() - Used to removed the instance from the canvas.
     * eventSetup() - Used to bind an event and handler to the instance.
     * setVisible() / isVisible() - Show or hide the shape.
     */
    public abstract static class Shape {
        private final int id;
        private final String typeName;
        private Canvas canvas;
        private final List<Binding> events = new ArrayList<>();
        private boolean ready = false;
        private boolean erased = false;
        private boolean visible = true;
        private double angle = 0;
        private String anchorMode = "center";
        private double offsetX = 0;
        private double offsetY = 0;

        Shape(String typeName) {
            this.canvas = newestCanvas();
            this.id = newId();
            this.typeName = typeName;
        }

        /** The kind of shape, like "Rectangle". */
        public String getType() {
            return typeName;
        }

        /** The shape's ID number. */
        public int getId() {
            return id;
        }

        public boolean isVisible() {
            return visible;
        }

        /** true = Shape can be seen. false = Shape cannot be seen. */
        public void setVisible(boolean visible) {
            this.visible = visible;
            changed();
        }

        /** How far the shape has been rotated, in degrees. */
        public double getAngle() {
            return angle;
        }

        /** Sets how far the shape is rotated, in degrees. */
        public void setAngle(double angle) {
            this.angle = angle;
            changed();
        }

        /** Used to rotate the shape by x degrees. Negative values rotate the opposite direction. */
        public void rotate(double angle) {
            rotateAround(angle, "center");
        }

        /** Used to removed the instance from the canvas. */
        public void erase() {
            synchronized (LOCK) {
                if (erased) {
                    return;
                }
                erased = true;
                ready = false;
                canvas.shapes.remove(id);
                SHAPES.remove(id);
                broadcast(map("type", "erase", "id", id));
            }
        }

        /** Used to bind an event and handler to the instance. */
        public void eventSetup(String event, EventHandler handler) {
            Map<String, Object> spec = parseEvent(event);
            checkHandler(handler);
            synchronized (LOCK) {
                events.add(new Binding(spec, handler));
            }
            changed();
        }

        /** Used to bind an event to a handler that does not need the event. */
        public void eventSetup(String event, Runnable handler) {
            eventSetup(event, withoutEvent(handler));
        }

        /** The canvas the shape is on. Use the canvas's add() method to move it to a different one. */
        public Canvas getCanvas() {
            return canvas;
        }

        /** Used to print information about an instance. */
        @Override
        public String toString() {
            return "Object: " + getType() + "\t ID: " + id;
        }

        // Everything below is used internally by Easy App.

        /** Adds the finished shape to the canvas. */
        void show() {
            synchronized (LOCK) {
                ready = true;
                canvas.shapes.put(id, this);
                SHAPES.put(id, this);
                changed();
            }
        }

        void moveTo(Canvas other) {
            if (erased || other == canvas) {
                return;
            }
            canvas.shapes.remove(id);
            broadcast(map("type", "erase", "id", id));
            canvas = other;
            canvas.shapes.put(id, this);
            changed();
        }

        void changed() {
            synchronized (LOCK) {
                if (ready && !erased) {
                    broadcast(map("type", "shape", "canvas", canvas.getId(), "shape", toMap()));
                }
            }
        }

        abstract double[] center();

        double[] anchor(String mode) {
            return center();
        }

        void rotateAround(double degrees, String mode) {
            double[] anchor = anchor(mode);
            // Keep the new anchor point where it is on screen, then turn around it.
            double[] moved = transformPoint(anchor);
            offsetX = moved[0] - anchor[0];
            offsetY = moved[1] - anchor[1];
            anchorMode = mode;
            setAngle(angle + degrees);
        }

        /** Where a point of the shape ends up after rotation. */
        private double[] transformPoint(double[] point) {
            double[] anchor = anchor(anchorMode);
            double radians = Math.toRadians(angle);
            double dx = point[0] - anchor[0];
            double dy = point[1] - anchor[1];
            return new double[] {
                dx * Math.cos(radians) - dy * Math.sin(radians) + anchor[0] + offsetX,
                dx * Math.sin(radians) + dy * Math.cos(radians) + anchor[1] + offsetY,
            };
        }

        Map<String, Object> toMap() {
            Map<String, Object> shape = geometry();
            double[] anchor = anchor(anchorMode);
            shape.put("id", id);
            shape.put("visible", visible);
            shape.put("angle", round(angle));
            shape.put("anchor", roundList(anchor));
            shape.put("offset", roundList(new double[] {offsetX, offsetY}));
            shape.put("events", specs(events));
            return shape;
        }

        abstract Map<String, Object> geometry();
    }

    /** A shape with a color. */
    public abstract static class ColoredShape extends Shape {
        private String color = "black";

        ColoredShape(String typeName) {
            super(typeName);
        }

        public String getColor() {
            return color;
        }

        /** Color name, like "red", or hexadecimal color value, like "#FF0000". */
        public void setColor(String color) {
            this.color = checkColor(color, "color");
            changed();
        }

        /** RGB color value, like setColor(255, 0, 0). */
        public void setColor(int red, int green, int blue) {
            setColor(rgbConvert(red, green, blue));
        }
    }

    /** A shape with a color, a border, and dashes. */
    public abstract static class FilledShape extends ColoredShape {
        private String borderColor = null;
        private double borderWidth = 0;
        private double dashes = 0;

        FilledShape(String typeName) {
            super(typeName);
        }

        public String getBorderColor() {
            return borderColor;
        }

        /** Color of the border. Use null for no border. */
        public void setBorderColor(String borderColor) {
            this.borderColor = borderColor == null ? null : checkColor(borderColor, "borderColor");
            changed();
        }

        public void setBorderColor(int red, int green, int blue) {
            setBorderColor(rgbConvert(red, green, blue));
        }

        public double getBorderWidth() {
            return borderWidth;
        }

        /** Size of the border in pixels. */
        public void setBorderWidth(double borderWidth) {
            this.borderWidth = borderWidth;
            changed();
        }

        public double getDashes() {
            return dashes;
        }

        /** Size of the dashes for the border in pixels. Use 0 for a solid border. */
        public void setDashes(double dashes) {
            this.dashes = dashes;
            changed();
        }

        Map<String, Object> paint(Map<String, Object> shape) {
            shape.put("fill", cssColor(getColor()));
            shape.put("stroke", cssColor(borderColor));
            shape.put("strokeWidth", round(borderWidth(borderColor, borderWidth)));
            shape.put("dash", dashList(dashes));
            return shape;
        }
    }

    /**
     * Draws a rectangle from the top-left corner (x, y) with a given width and height.
     *
     * Use rotate(45, true) to turn it around its top-left corner instead of its center.
     */
    public static class Rectangle extends FilledShape {
        private double x;
        private double y;
        private double width;
        private double height;

        public Rectangle(double x, double y, double width, double height) {
            super("Rectangle");
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            show();
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        /** Moves the rectangle's top-left corner. */
        public void setXY(double x, double y) {
            this.x = x;
            this.y = y;
            changed();
        }

        public void setX(double x) {
            setXY(x, y);
        }

        public void setY(double y) {
            setXY(x, y);
        }

        public double getWidth() {
            return width;
        }

        public void setWidth(double width) {
            this.width = width;
            changed();
        }

        public double getHeight() {
            return height;
        }

        public void setHeight(double height) {
            this.height = height;
            changed();
        }

        /**
         * Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
         * Set fromTopLeft to true to rotate around the top-left corner instead of the center.
         */
        public void rotate(double angle, boolean fromTopLeft) {
            rotateAround(angle, fromTopLeft ? "top_left" : "center");
        }

        @Override
        double[] anchor(String mode) {
            return mode.equals("top_left") ? new double[] {x, y} : center();
        }

        @Override
        double[] center() {
            return new double[] {x + width / 2, y + height / 2};
        }

        @Override
        Map<String, Object> geometry() {
            return paint(map("kind", "polygon",
                "points", roundList(new double[] {x, y, x + width, y, x + width, y + height, x, y + height})));
        }
    }

    /** Draws a regular polygon, n sided shape with equal sides. */
    public static class RegPolygon extends FilledShape {
        private int nsides;
        private double centerX;
        private double centerY;
        private double radius;

        public RegPolygon(int nsides, double centerX, double centerY, double radius) {
            super("Regular Polygon");
            this.nsides = checkSides(nsides);
            this.centerX = centerX;
            this.centerY = centerY;
            this.radius = radius;
            show();
        }

        @Override
        public String getType() {
            return nsides + "-Sided Regular Polygon";
        }

        public int getNsides() {
            return nsides;
        }

        /** The number of sides the polygon has. */
        public void setNsides(int nsides) {
            this.nsides = checkSides(nsides);
            changed();
        }

        public double getCenterX() {
            return centerX;
        }

        public double getCenterY() {
            return centerY;
        }

        /** Moves the polygon's center. */
        public void setCenter(double centerX, double centerY) {
            this.centerX = centerX;
            this.centerY = centerY;
            changed();
        }

        public double getRadius() {
            return radius;
        }

        /** The distance in pixels from the center to any outer point. */
        public void setRadius(double radius) {
            this.radius = radius;
            changed();
        }

        @Override
        double[] center() {
            return new double[] {centerX, centerY};
        }

        @Override
        Map<String, Object> geometry() {
            double[] points = new double[nsides * 2];
            for (int i = 0; i < nsides; i++) {
                double angle = 2 * Math.PI * i / nsides;
                points[i * 2] = centerX + radius * Math.cos(angle);
                points[i * 2 + 1] = centerY + radius * Math.sin(angle);
            }
            return paint(map("kind", "polygon", "points", roundList(points)));
        }
    }

    /** Draws a polygon using a list of x y coordinates, like new Polygon(25, 25, 150, 25, 200, 200). */
    public static class Polygon extends FilledShape {
        private double[] points;

        public Polygon(double... points) {
            super("Polygon");
            this.points = checkPoints(points);
            show();
        }

        @Override
        public String getType() {
            return points.length / 2 + "-Sided Polygon";
        }

        public double[] getPoints() {
            return points.clone();
        }

        /** A list of x y coordinates identifying the points of the polygon. */
        public void setPoints(double... points) {
            this.points = checkPoints(points);
            changed();
        }

        @Override
        double[] center() {
            return averagePoint(points);
        }

        @Override
        Map<String, Object> geometry() {
            return paint(map("kind", "polygon", "points", roundList(points)));
        }
    }

    /**
     * Draws a line from (x1, y1) to (x2, y2), like new Line(100, 100, 200, 200).
     * Give more x y coordinates to draw a line through many points.
     */
    public static class Line extends ColoredShape {
        private double[] points;
        private double thickness = 5;
        private double dashes = 0;
        private boolean arrowStart = false;
        private boolean arrowEnd = false;
        private String style = "round";

        public Line(double... points) {
            super("Line");
            if (points == null || points.length < 4) {
                throw new EasyAppException("You must give a line at least 2 points, like new Line(100, 100, 200, 200).");
            }
            this.points = checkPoints(points);
            show();
        }

        public double[] getPoints() {
            return points.clone();
        }

        /** A list of x y coordinates the line goes through. */
        public void setPoints(double... points) {
            this.points = checkPoints(points);
            changed();
        }

        /** Moves the start of the line. */
        public void setXY1(double x, double y) {
            points[0] = x;
            points[1] = y;
            changed();
        }

        /** Moves the end of the line. */
        public void setXY2(double x, double y) {
            points[points.length - 2] = x;
            points[points.length - 1] = y;
            changed();
        }

        public double getThickness() {
            return thickness;
        }

        /** The width of the line in pixels. */
        public void setThickness(double thickness) {
            this.thickness = thickness;
            changed();
        }

        public double getDashes() {
            return dashes;
        }

        /** Size of the dashes in pixels. Use 0 for a solid line. */
        public void setDashes(double dashes) {
            this.dashes = dashes;
            changed();
        }

        public boolean getArrowStart() {
            return arrowStart;
        }

        /** Add an arrow to the start of the line. */
        public void setArrowStart(boolean arrowStart) {
            this.arrowStart = arrowStart;
            changed();
        }

        public boolean getArrowEnd() {
            return arrowEnd;
        }

        /** Add an arrow to the end of the line. */
        public void setArrowEnd(boolean arrowEnd) {
            this.arrowEnd = arrowEnd;
            changed();
        }

        public String getStyle() {
            return style;
        }

        /** "round" (the default) or "cut" for square line ends. */
        public void setStyle(String style) {
            this.style = checkStyle(style, "Line", "round", "cut");
            changed();
        }

        @Override
        double[] center() {
            return averagePoint(points);
        }

        @Override
        Map<String, Object> geometry() {
            return map("kind", "line", "points", roundList(points), "color", cssColor(getColor()),
                "width", round(thickness), "dash", dashList(dashes), "arrowStart", arrowStart,
                "arrowEnd", arrowEnd, "style", style);
        }
    }

    /** Draws a circle with a center coordinate and a radius. */
    public static class Circle extends FilledShape {
        private double centerX;
        private double centerY;
        private double radius;

        public Circle(double centerX, double centerY, double radius) {
            super("Circle");
            this.centerX = centerX;
            this.centerY = centerY;
            this.radius = radius;
            show();
        }

        public double getCenterX() {
            return centerX;
        }

        public double getCenterY() {
            return centerY;
        }

        /** Moves the circle's center. */
        public void setCenter(double centerX, double centerY) {
            this.centerX = centerX;
            this.centerY = centerY;
            changed();
        }

        public double getRadius() {
            return radius;
        }

        /** The measurement in pixels from the center of the circle to the edge. */
        public void setRadius(double radius) {
            this.radius = radius;
            changed();
        }

        @Override
        double[] center() {
            return new double[] {centerX, centerY};
        }

        @Override
        Map<String, Object> geometry() {
            return paint(map("kind", "ellipse", "cx", round(centerX), "cy", round(centerY),
                "rx", round(radius), "ry", round(radius)));
        }
    }

    /** Draws an oval with a center coordinate, a width, and a height. */
    public static class Oval extends FilledShape {
        private double centerX;
        private double centerY;
        private double width;
        private double height;

        public Oval(double centerX, double centerY, double width, double height) {
            super("Oval");
            this.centerX = centerX;
            this.centerY = centerY;
            this.width = width;
            this.height = height;
            show();
        }

        public double getCenterX() {
            return centerX;
        }

        public double getCenterY() {
            return centerY;
        }

        /** Moves the oval's center. */
        public void setCenter(double centerX, double centerY) {
            this.centerX = centerX;
            this.centerY = centerY;
            changed();
        }

        public double getWidth() {
            return width;
        }

        public void setWidth(double width) {
            this.width = width;
            changed();
        }

        public double getHeight() {
            return height;
        }

        public void setHeight(double height) {
            this.height = height;
            changed();
        }

        @Override
        double[] center() {
            return new double[] {centerX, centerY};
        }

        @Override
        Map<String, Object> geometry() {
            return paint(map("kind", "ellipse", "cx", round(centerX), "cy", round(centerY),
                "rx", round(width / 2), "ry", round(height / 2)));
        }
    }

    /**
     * Draws a arc using a slice of an oval. sweepAngle is how much of the arc to show, in degrees.
     * The arc comes in three styles: "pieslice" (the default), "chord", and "arc".
     */
    public static class Arc extends FilledShape {
        private double centerX;
        private double centerY;
        private double width;
        private double height;
        private double sweepAngle;
        private String style = "pieslice";

        public Arc(double centerX, double centerY, double width, double height, double sweepAngle) {
            super("Arc");
            this.centerX = centerX;
            this.centerY = centerY;
            this.width = width;
            this.height = height;
            this.sweepAngle = sweepAngle;
            show();
        }

        public double getCenterX() {
            return centerX;
        }

        public double getCenterY() {
            return centerY;
        }

        /** Moves the center of the oval used to create the arc. */
        public void setCenter(double centerX, double centerY) {
            this.centerX = centerX;
            this.centerY = centerY;
            changed();
        }

        public double getWidth() {
            return width;
        }

        public void setWidth(double width) {
            this.width = width;
            changed();
        }

        public double getHeight() {
            return height;
        }

        public void setHeight(double height) {
            this.height = height;
            changed();
        }

        public double getSweepAngle() {
            return sweepAngle;
        }

        /** The amount of the arc to show. From 0 to the angle in degrees identified. */
        public void setSweepAngle(double sweepAngle) {
            this.sweepAngle = sweepAngle;
            changed();
        }

        public String getStyle() {
            return style;
        }

        /** "pieslice", "chord", or "arc". The "arc" style only draws the outline. */
        public void setStyle(String style) {
            this.style = checkStyle(style, "Arc", "pieslice", "chord", "arc");
            changed();
        }

        @Override
        double[] center() {
            return new double[] {centerX, centerY};
        }

        @Override
        Map<String, Object> geometry() {
            // Without a border color, the arc's outline uses its color (the "arc" style is only an outline).
            String strokeColor = getBorderColor() == null ? getColor() : getBorderColor();
            String fill;
            double strokeWidth;
            if (style.equals("arc")) {
                fill = "none";
                strokeWidth = Math.max(getBorderWidth(), 1);
            } else {
                fill = cssColor(getColor());
                strokeWidth = borderWidth(getBorderColor(), getBorderWidth());
            }
            return map("kind", "arc", "style", style, "cx", round(centerX), "cy", round(centerY),
                "rx", round(width / 2), "ry", round(height / 2), "start", 0, "extent", round(sweepAngle),
                "fill", fill, "stroke", cssColor(strokeColor), "strokeWidth", round(strokeWidth),
                "dash", dashList(getDashes()));
        }
    }

    // --- Text and Images ---

    /** Draws text from a center coordinate. */
    public static class Text extends ColoredShape {
        private double centerX;
        private double centerY;
        private String text;
        private String font = "Arial";
        private double size = 16;
        private boolean bold = false;
        private boolean italic = false;
        private boolean underline = false;
        private boolean strikethrough = false;

        public Text(double centerX, double centerY, String text) {
            super("Text");
            this.centerX = centerX;
            this.centerY = centerY;
            this.text = text == null ? "" : text;
            show();
        }

        public double getCenterX() {
            return centerX;
        }

        public double getCenterY() {
            return centerY;
        }

        /** Moves the center of the text. */
        public void setCenter(double centerX, double centerY) {
            this.centerX = centerX;
            this.centerY = centerY;
            changed();
        }

        public String getText() {
            return text;
        }

        /** The text you want to display. */
        public void setText(String text) {
            this.text = text == null ? "" : text;
            changed();
        }

        public String getFont() {
            return font;
        }

        /** The font family used for the text. Font must be installed on the computer to be used. */
        public void setFont(String font) {
            this.font = font;
            changed();
        }

        public double getSize() {
            return size;
        }

        /** The font size of the text. */
        public void setSize(double size) {
            this.size = size;
            changed();
        }

        public boolean isBold() {
            return bold;
        }

        public void setBold(boolean bold) {
            this.bold = bold;
            changed();
        }

        public boolean isItalic() {
            return italic;
        }

        public void setItalic(boolean italic) {
            this.italic = italic;
            changed();
        }

        public boolean isUnderline() {
            return underline;
        }

        public void setUnderline(boolean underline) {
            this.underline = underline;
            changed();
        }

        public boolean isStrikethrough() {
            return strikethrough;
        }

        public void setStrikethrough(boolean strikethrough) {
            this.strikethrough = strikethrough;
            changed();
        }

        @Override
        double[] center() {
            return new double[] {centerX, centerY};
        }

        @Override
        Map<String, Object> geometry() {
            return map("kind", "text", "x", round(centerX), "y", round(centerY), "text", text,
                "color", cssColor(getColor()), "font", font, "size", round(size), "bold", bold,
                "italic", italic, "underline", underline, "strike", strikethrough);
        }
    }

    /** Draws an image from an image file or a public image link. */
    public static class Image extends Shape {
        private double centerX;
        private double centerY;
        private ImageFile image;

        public Image(double centerX, double centerY, ImageFile image) {
            super("Image");
            this.centerX = centerX;
            this.centerY = centerY;
            this.image = checkImage(image);
            show();
        }

        /** Draws an image straight from a file name or a public image link. */
        public Image(double centerX, double centerY, String filename) {
            this(centerX, centerY, openImage(filename));
        }

        public double getCenterX() {
            return centerX;
        }

        public double getCenterY() {
            return centerY;
        }

        /** Moves the center of the image. */
        public void setCenter(double centerX, double centerY) {
            this.centerX = centerX;
            this.centerY = centerY;
            changed();
        }

        public ImageFile getImage() {
            return image;
        }

        /** Changes the picture. */
        public void setImage(ImageFile image) {
            this.image = checkImage(image);
            changed();
        }

        /** Changes the picture to a file name or a public image link. */
        public void setImage(String filename) {
            setImage(openImage(filename));
        }

        @Override
        double[] center() {
            return new double[] {centerX, centerY};
        }

        @Override
        Map<String, Object> geometry() {
            return map("kind", "image", "x", round(centerX), "y", round(centerY), "img", image.id);
        }

        private static ImageFile checkImage(ImageFile image) {
            if (image == null) {
                throw new EasyAppException("image must be made with EasyApp.openImage(\"file_name.png\").");
            }
            return image;
        }
    }

    // --- Internal helpers ---

    private static final class Binding {
        final Map<String, Object> spec;
        final EventHandler handler;

        Binding(Map<String, Object> spec, EventHandler handler) {
            this.spec = spec;
            this.handler = handler;
        }
    }

    private static void requireApp() {
        if (!loaded) {
            throw new EasyAppException("You must call EasyApp.loadApp() at the start of your program, before making anything else.");
        }
    }

    private static Canvas newestCanvas() {
        requireApp();
        Canvas newest = null;
        synchronized (LOCK) {
            for (Widget widget : WIDGETS.values()) {
                if (widget instanceof Canvas) {
                    newest = (Canvas) widget;
                }
            }
        }
        if (newest == null) {
            throw new EasyAppException("Make a canvas before you draw on it, like new EasyApp.Canvas(600, 600).");
        }
        return newest;
    }

    private static int newId() {
        synchronized (LOCK) {
            return ++nextId;
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }

    private static int intValue(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private static String checkColor(String color, String name) {
        if (color == null) {
            throw new EasyAppException(name + " must be a color name, a hex value like \"#FF0000\", or RGB values like (255, 0, 0).");
        }
        return color;
    }

    private static EventHandler checkHandler(EventHandler handler) {
        if (handler == null) {
            throw new EasyAppException("The handler is missing. Use a lambda like () -> { ... } or event -> { ... }.");
        }
        return handler;
    }

    private static EventHandler withoutEvent(Runnable handler) {
        if (handler == null) {
            checkHandler(null);
        }
        return event -> handler.run();
    }

    private static double checkSize(double value, String name) {
        if (!(value >= 0)) {
            throw new EasyAppException(name + " must be 0 or more, not " + value + ".");
        }
        return value;
    }

    private static String checkAlign(String align) {
        if (align == null || !List.of("left", "center", "right", "stretch").contains(align)) {
            throw new EasyAppException("align must be \"left\", \"center\", \"right\", or \"stretch\", not \"" + align + "\".");
        }
        return align;
    }

    private static int checkSides(int nsides) {
        if (nsides < 3) {
            throw new EasyAppException("nsides must be a whole number that is 3 or more.");
        }
        return nsides;
    }

    private static double[] checkPoints(double[] points) {
        if (points == null || points.length % 2 != 0) {
            throw new EasyAppException("The points list must have an even number of values as it should contain xy coordinate pairs.");
        }
        if (points.length < 4) {
            throw new EasyAppException("The points list needs at least 2 points (4 numbers).");
        }
        return points.clone();
    }

    private static String checkStyle(String style, String shape, String... styles) {
        String lower = style == null ? "" : style.toLowerCase(Locale.ROOT);
        if (!Arrays.asList(styles).contains(lower)) {
            throw new EasyAppException(shape + " only supports these styles: " + String.join(", ", styles));
        }
        return lower;
    }

    private static final Pattern GRAY = Pattern.compile("gr[ae]y(\\d{1,3})");
    private static final Pattern SHADE = Pattern.compile("([a-z]+)[1-4]");     // Tkinter shades, like "SkyBlue1"

    /** Turns a Tkinter style color into a color the browser understands. */
    private static String cssColor(String color) {
        if (color == null || color.isEmpty()) {
            return "none";
        }
        color = color.trim();
        if (color.startsWith("#")) {
            String digits = color.substring(1);
            if (digits.length() == 9 || digits.length() == 12) {
                int size = digits.length() / 3;
                StringBuilder hex = new StringBuilder("#");
                for (int i = 0; i < 3; i++) {
                    hex.append(digits, i * size, i * size + 2);
                }
                return hex.toString();
            }
            return color;
        }
        String name = color.replace(" ", "").toLowerCase(Locale.ROOT);
        Matcher gray = GRAY.matcher(name);
        if (gray.matches() && Integer.parseInt(gray.group(1)) <= 100) {
            int level = (int) Math.round(Integer.parseInt(gray.group(1)) * 2.55);
            return String.format("#%02x%02x%02x", level, level, level);
        }
        Matcher shade = SHADE.matcher(name);
        return shade.matches() ? shade.group(1) : name;
    }

    private static double borderWidth(String borderColor, double borderWidth) {
        if (borderColor == null || borderColor.isEmpty()) {
            return 0;
        }
        return Math.max(borderWidth, 1);
    }

    private static List<Object> dashList(double dashes) {
        return dashes > 0 ? List.of(round(dashes), round(dashes)) : null;
    }

    private static Number round(double value) {
        double rounded = Math.round(value * 1000) / 1000.0;
        if (rounded == Math.rint(rounded) && Math.abs(rounded) < 1e15) {
            return (long) rounded;
        }
        return rounded;
    }

    private static List<Object> roundList(double[] values) {
        List<Object> list = new ArrayList<>();
        for (double value : values) {
            list.add(round(value));
        }
        return list;
    }

    private static double[] averagePoint(double[] points) {
        double x = 0;
        double y = 0;
        for (int i = 0; i < points.length; i += 2) {
            x += points[i];
            y += points[i + 1];
        }
        int count = points.length / 2;
        return new double[] {x / count, y / count};
    }

    private static String extension(String path) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        int dot = path.lastIndexOf('.');
        return dot > slash ? path.substring(dot).toLowerCase(Locale.ROOT) : "";
    }

    /** Guesses an image's type from its first bytes, for servers that do not say. */
    private static String sniffImageType(byte[] data) {
        if (startsWith(data, new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'})) {
            return "image/png";
        }
        if (startsWith(data, "GIF87a".getBytes(StandardCharsets.US_ASCII))
                || startsWith(data, "GIF89a".getBytes(StandardCharsets.US_ASCII))) {
            return "image/gif";
        }
        if (startsWith(data, new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff})) {
            return "image/jpeg";
        }
        if (data.length >= 12 && new String(data, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                && new String(data, 8, 4, StandardCharsets.US_ASCII).equals("WEBP")) {
            return "image/webp";
        }
        if (startsWith(data, "BM".getBytes(StandardCharsets.US_ASCII))) {
            return "image/bmp";
        }
        String start = new String(data, 0, Math.min(data.length, 1024), StandardCharsets.ISO_8859_1);
        if (start.toLowerCase(Locale.ROOT).contains("<svg")) {
            return "image/svg+xml";
        }
        return null;
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isUrl(String filename) {
        if (filename == null) {
            return false;
        }
        String lower = filename.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    private static Path findFile(String filename) {
        if (filename != null) {
            Path path = outDir.resolve(filename);
            if (Files.isRegularFile(path)) {
                return path;
            }
        }
        throw new EasyAppException("Could not find the file \"" + filename + "\". "
            + "Make sure it is in the same folder you run your program from.");
    }

    // --- Events ---

    private static final Map<String, String> EVENT_TYPES = Map.ofEntries(
        Map.entry("Button", "down"), Map.entry("ButtonPress", "down"), Map.entry("ButtonRelease", "up"),
        Map.entry("Motion", "move"), Map.entry("Key", "keydown"), Map.entry("KeyPress", "keydown"),
        Map.entry("KeyRelease", "keyup"), Map.entry("Enter", "enter"), Map.entry("Leave", "leave"),
        Map.entry("FocusIn", "focusin"), Map.entry("FocusOut", "focusout"), Map.entry("MouseWheel", "wheel"));
    private static final Map<String, String> MODIFIERS = Map.of(
        "Shift", "Shift", "Control", "Control", "Alt", "Alt", "Option", "Alt", "Meta", "Meta", "Command", "Meta");
    // Browser key names -> Tkinter style key symbols
    private static final Map<String, String> KEY_KEYSYMS = Map.ofEntries(
        Map.entry("ArrowUp", "Up"), Map.entry("ArrowDown", "Down"), Map.entry("ArrowLeft", "Left"),
        Map.entry("ArrowRight", "Right"), Map.entry("Enter", "Return"), Map.entry("Escape", "Escape"),
        Map.entry("Backspace", "BackSpace"), Map.entry("Tab", "Tab"), Map.entry("Delete", "Delete"),
        Map.entry("Home", "Home"), Map.entry("End", "End"), Map.entry("PageUp", "Prior"),
        Map.entry("PageDown", "Next"), Map.entry("Insert", "Insert"), Map.entry("CapsLock", "Caps_Lock"));
    // Typed characters -> Tkinter style key symbols
    private static final Map<String, String> CHAR_KEYSYMS = Map.ofEntries(
        Map.entry(" ", "space"), Map.entry("!", "exclam"), Map.entry("\"", "quotedbl"), Map.entry("#", "numbersign"),
        Map.entry("$", "dollar"), Map.entry("%", "percent"), Map.entry("&", "ampersand"), Map.entry("'", "apostrophe"),
        Map.entry("(", "parenleft"), Map.entry(")", "parenright"), Map.entry("*", "asterisk"), Map.entry("+", "plus"),
        Map.entry(",", "comma"), Map.entry("-", "minus"), Map.entry(".", "period"), Map.entry("/", "slash"),
        Map.entry(":", "colon"), Map.entry(";", "semicolon"), Map.entry("<", "less"), Map.entry("=", "equal"),
        Map.entry(">", "greater"), Map.entry("?", "question"), Map.entry("@", "at"), Map.entry("[", "bracketleft"),
        Map.entry("\\", "backslash"), Map.entry("]", "bracketright"), Map.entry("^", "asciicircum"),
        Map.entry("_", "underscore"), Map.entry("`", "grave"), Map.entry("{", "braceleft"), Map.entry("|", "bar"),
        Map.entry("}", "braceright"), Map.entry("~", "asciitilde"));
    private static final Map<String, String> KEYSYM_ALIASES = Map.of(
        "Page_Up", "Prior", "Page_Down", "Next", "Enter", "Return", "Esc", "Escape");
    private static final Set<String> KNOWN_KEYSYMS = new HashSet<>();

    static {
        KNOWN_KEYSYMS.addAll(KEY_KEYSYMS.values());
        KNOWN_KEYSYMS.addAll(CHAR_KEYSYMS.values());
        for (String key : new String[] {"Shift", "Control", "Alt", "Meta"}) {
            KNOWN_KEYSYMS.add(key + "_L");
            KNOWN_KEYSYMS.add(key + "_R");
        }
        for (int n = 1; n <= 24; n++) {
            KNOWN_KEYSYMS.add("F" + n);
        }
    }

    private static Map<String, Object> spec(String kind, int button, int drag, String key, List<String> modifiers) {
        return map("t", kind, "b", button, "drag", drag, "k", key, "m", modifiers);
    }

    /** Turns an event string like "<Button-1>" into something the browser can match. */
    private static Map<String, Object> parseEvent(String sequence) {
        EasyAppException error = new EasyAppException("\"" + sequence + "\" is not an event Easy App understands. "
            + "Try something like \"<Button-1>\", \"<Key>\", or \"<Up>\".");
        if (sequence == null || sequence.isEmpty()) {
            throw error;
        }
        if (!(sequence.startsWith("<") && sequence.endsWith(">") && sequence.length() > 1)) {
            if (sequence.length() == 1) {
                return spec("keydown", 0, 0, CHAR_KEYSYMS.getOrDefault(sequence, sequence), List.of());
            }
            throw error;
        }
        String[] tokens = sequence.substring(1, sequence.length() - 1).split("-", -1);
        for (String token : tokens) {
            if (token.isEmpty()) {
                throw error;
            }
        }
        List<String> modifiers = new ArrayList<>();
        int clicks = 1;
        int drag = 0;
        int i = 0;
        while (i < tokens.length - 1) {
            String token = tokens[i];
            if (MODIFIERS.containsKey(token)) {
                modifiers.add(MODIFIERS.get(token));
            } else if (token.equals("Double")) {
                clicks = 2;
            } else if (token.equals("Triple")) {
                clicks = 3;
            } else if (token.matches("(B|Button)[1-3]")) {
                drag = token.charAt(token.length() - 1) - '0';
            } else {
                break;
            }
            i++;
        }
        String[] rest = Arrays.copyOfRange(tokens, i, tokens.length);
        if (rest.length > 2) {
            throw error;
        }
        String kind;
        String detail;
        if (EVENT_TYPES.containsKey(rest[0])) {
            kind = EVENT_TYPES.get(rest[0]);
            detail = rest.length == 2 ? rest[1] : null;
        } else if (rest.length == 1) {
            detail = rest[0];
            kind = detail.matches("\\d+") ? "down" : "keydown";
        } else {
            throw error;
        }
        int button = 0;
        String key = null;
        if (kind.equals("down") || kind.equals("up")) {
            if (detail != null) {
                if (!detail.matches("[1-5]")) {
                    throw error;
                }
                button = Integer.parseInt(detail);
            }
            if (clicks > 1) {
                if (!kind.equals("down")) {
                    throw error;
                }
                kind = clicks == 2 ? "double" : "triple";
            }
        } else if (kind.equals("keydown") || kind.equals("keyup")) {
            if (detail != null) {
                key = CHAR_KEYSYMS.getOrDefault(detail, KEYSYM_ALIASES.getOrDefault(detail, detail));
                if (key.length() != 1 && !KNOWN_KEYSYMS.contains(key)) {
                    throw error;
                }
            }
        } else if (detail != null) {
            throw error;
        }
        return spec(kind, button, drag, key, modifiers);
    }

    private static List<Object> specs(List<Binding> bindings) {
        List<Object> list = new ArrayList<>();
        for (Binding binding : bindings) {
            list.add(binding.spec);
        }
        return list;
    }

    // --- Running handlers and timers ---

    /** Something waiting to run. Jobs with the same key replace each other, so a slow program does not fall behind. */
    private static final class Job {
        final String key;
        final Runnable code;

        Job(String key, Runnable code) {
            this.key = key;
            this.code = code;
        }
    }

    /** Thrown inside a handler when the app closes while a dialog is open. */
    private static final class StopRequest extends RuntimeException {
    }

    private static void runLater(String key, Runnable code) {
        synchronized (WAKE) {
            for (int i = JOBS.size() - 1; key != null && i >= 0 && JOBS.get(i).key != null; i--) {
                if (JOBS.get(i).key.equals(key)) {
                    JOBS.remove(i);
                    break;
                }
            }
            JOBS.add(new Job(key, code));
            WAKE.notifyAll();
        }
    }

    /** Runs handlers and timers one at a time, taking turns between the two. */
    private static void work() {
        boolean timerFirst = true;
        while (true) {
            Runnable next = null;
            synchronized (WAKE) {
                while (next == null) {
                    while (!TIMERS.isEmpty() && !TIMERS.peek().running) {
                        TIMERS.poll();
                    }
                    boolean timing = timersOn && !TIMERS.isEmpty();
                    long wait = timing ? TIMERS.peek().due - System.nanoTime() : 0;
                    if (timing && wait <= 0 && (timerFirst || JOBS.isEmpty())) {
                        next = TIMERS.poll()::run;
                        timerFirst = false;
                    } else if (!JOBS.isEmpty()) {
                        next = JOBS.remove(0).code;
                        timerFirst = true;
                    } else {
                        try {
                            if (timing) {
                                WAKE.wait(wait / 1_000_000, (int) (wait % 1_000_000));
                            } else {
                                WAKE.wait();
                            }
                        } catch (InterruptedException error) {
                            return;
                        }
                    }
                }
            }
            try {
                next.run();
            } catch (StopRequest request) {
                stopped = true;
            } catch (Throwable error) {
                error.printStackTrace();
            }
        }
    }

    /** Handles everything the person did in the browser, in order. */
    private static void receive(Map<?, ?> body) {
        if (!RUN_ID.equals(body.get("run")) || !(body.get("items") instanceof List)) {
            return;
        }
        for (Object entry : (List<?>) body.get("items")) {
            if (!(entry instanceof Map) || !(((Map<?, ?>) entry).get("target") instanceof Number)) {
                continue;
            }
            Map<?, ?> item = (Map<?, ?>) entry;
            Map<?, ?> data = item.get("event") instanceof Map ? (Map<?, ?>) item.get("event") : Map.of();
            if ("event".equals(item.get("type"))) {
                receiveEvent(item, intValue(item.get("target")), data);
            } else if ("use".equals(item.get("type"))) {
                receiveUse(item, intValue(item.get("target")), data);
            }
        }
    }

    private static void receiveEvent(Map<?, ?> item, int target, Map<?, ?> data) {
        Object thing = null;
        Binding binding;
        int index = item.get("index") instanceof Number ? intValue(item.get("index")) : -1;
        synchronized (LOCK) {
            List<Binding> bindings = APP_EVENTS;
            if (SHAPES.containsKey(target)) {
                thing = SHAPES.get(target);
                bindings = SHAPES.get(target).events;
            } else if (WIDGETS.containsKey(target)) {
                thing = WIDGETS.get(target);
                bindings = WIDGETS.get(target).events;
            } else if (target != 0) {
                return;
            }
            if (index < 0 || index >= bindings.size()) {
                return;
            }
            binding = bindings.get(index);
        }
        Event event = new Event(binding.spec, data, thing);
        String key = Boolean.TRUE.equals(item.get("coalesce")) ? target + ":" + index : null;
        runLater(key, () -> binding.handler.handle(event));
    }

    private static void receiveUse(Map<?, ?> item, int target, Map<?, ?> data) {
        EventHandler handler;
        Control control;
        synchronized (LOCK) {
            if (!(WIDGETS.get(target) instanceof Control)) {
                return;
            }
            control = (Control) WIDGETS.get(target);
            // A different rev means the program changed the value before it heard about this.
            if (!control.enabled || intValue(item.get("rev")) != ((Widget) control).rev || !control.use(item.get("value"))) {
                return;
            }
            handler = control.handler;
        }
        if (handler != null) {
            boolean clicked = control instanceof Button;
            Event event = new Event(map("t", clicked ? "click" : "change"), data, control);
            runLater(clicked ? null : "use:" + target, () -> handler.handle(event));
        }
    }

    /** Shows a dialog in the browser and waits for the answer. */
    private static Map<?, ?> ask(String style, String text, String title, List<String> buttons, Object... more) {
        requireApp();
        if (server == null) {
            throw new EasyAppException("Easy App could not start its web server, so it cannot show messages.");
        }
        Map<String, Object> message = map("type", "dialog", "style", style, "text", String.valueOf(text),
            "title", String.valueOf(title), "buttons", buttons, "input", null, "value", "", "accept", "", "min", null, "max", null);
        message.putAll(map(more));
        BlockingQueue<Map<?, ?>> answers = new LinkedBlockingQueue<>();
        int token = newId();
        message.put("token", token);
        synchronized (LOCK) {
            WAITING.put(token, message);
            ANSWERS.put(token, answers);
            broadcast(message);
        }
        try {
            while (true) {
                Map<?, ?> answer = answers.poll(200, TimeUnit.MILLISECONDS);
                if (answer != null) {
                    return answer;
                }
                if (stopped || tabClosed()) {
                    if (Thread.currentThread() == worker) {
                        throw new StopRequest();
                    }
                    System.exit(0);
                }
            }
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new StopRequest();
        } finally {
            synchronized (LOCK) {
                WAITING.remove(token);
                ANSWERS.remove(token);
                broadcast(map("type", "dialogDone", "token", token));
            }
        }
    }

    // --- Talking to the browser ---

    private static Map<String, Object> map(Object... keysAndValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }

    private static Map<String, Object> appMap() {
        return map("title", title, "background", cssColor(appColor), "align", appAlign, "padding", round(appPadding),
            "spacing", round(appSpacing), "events", specs(APP_EVENTS));
    }

    private static Map<String, Object> snapshot(boolean saved) {
        synchronized (LOCK) {
            List<Object> widgets = new ArrayList<>();
            for (Widget widget : WIDGETS.values()) {
                Map<String, Object> data = widget.toMap();
                if (widget instanceof Canvas) {
                    data.put("shapes", ((Canvas) widget).shapeMaps());
                }
                if (saved && widget instanceof TextBox && ((TextBox) widget).password) {
                    data.put("value", "");      // Never write a password to index.html.
                }
                widgets.add(data);
            }
            Map<String, Object> images = new LinkedHashMap<>();
            for (Map.Entry<Integer, String> image : IMAGES.entrySet()) {
                images.put(String.valueOf(image.getKey()), image.getValue());
            }
            return map("run", RUN_ID, "app", appMap(), "widgets", widgets, "images", images);
        }
    }

    private static void broadcast(Object message) {
        synchronized (LOCK) {
            for (BlockingQueue<Object> client : CLIENTS) {
                client.add(message);
            }
        }
    }

    private static BlockingQueue<Object> addClient() {
        BlockingQueue<Object> client = new LinkedBlockingQueue<>();
        synchronized (LOCK) {
            connectedBefore = true;
            client.add(map("type", "scene", "scene", snapshot(false)));
            if (WIDGETS.containsKey(focusId)) {
                client.add(map("type", "focus", "id", focusId));
            }
            client.addAll(WAITING.values());
            client.addAll(DOWNLOADS);
            DOWNLOADS.clear();
            CLIENTS.add(client);
        }
        return client;
    }

    /** True once every browser tab with the app has been closed for 3 seconds. */
    private static boolean tabClosed() {
        synchronized (LOCK) {
            for (Map<String, Object> message : WAITING.values()) {
                if (message.get("type").equals("save")) {
                    return false;
                }
            }
            return connectedBefore && CLIENTS.isEmpty() && System.currentTimeMillis() - lastSeen > 3000;
        }
    }

    private static void receiveSave(Map<?, ?> body) {
        Map<String, Object> message;
        synchronized (LOCK) {
            message = WAITING.remove(intValue(body.get("token")));
        }
        Object data = body.get("data");
        if (message == null || !message.get("type").equals("save") || !(data instanceof String) || !((String) data).contains(",")) {
            return;
        }
        Path path = outDir.resolve(message.get("name") + ".png");
        try {
            Files.write(path, Base64.getDecoder().decode(((String) data).split(",", 2)[1]));
            System.out.println("Saved " + path);
        } catch (IOException | IllegalArgumentException error) {
            System.out.println("Easy App could not save " + path + ": " + error.getMessage());
        }
    }

    private static void receiveAnswer(Map<?, ?> body) {
        synchronized (LOCK) {
            BlockingQueue<Map<?, ?>> answers = ANSWERS.get(intValue(body.get("token")));
            if (RUN_ID.equals(body.get("run")) && answers != null && body.get("answer") instanceof Map) {
                answers.add((Map<?, ?>) body.get("answer"));
            }
        }
    }

    private static void startServer(int startPort) {
        if (server != null) {
            return;
        }
        System.setProperty("sun.net.httpserver.nodelay", "true");
        for (int attempt = 0; attempt < 20 && server == null; attempt++) {
            try {
                server = HttpServer.create(new InetSocketAddress("127.0.0.1", startPort + attempt), 0);
            } catch (IOException error) {
                server = null;
            }
        }
        if (server == null) {
            System.out.println("Easy App could not start its web server, so your app will not work. "
                + "Try a different port, like EasyApp.loadApp(\"My App\", \"white\", 9000, true).");
            return;
        }
        port = server.getAddress().getPort();
        server.setExecutor(Executors.newCachedThreadPool(task -> {
            Thread thread = new Thread(task, "EasyApp-server");
            thread.setDaemon(true);
            return thread;
        }));
        server.createContext("/", EasyApp::handleRequest);
        // Threads copy daemon-ness from the thread that starts them, so start the server
        // from a daemon thread. That way it never keeps your program from ending.
        Thread starter = new Thread(server::start);
        starter.setDaemon(true);
        starter.start();
        try {
            starter.join();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }

    private static void handleRequest(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            cors(exchange);
            if (method.equals("OPTIONS")) {
                empty(exchange, 204);
            } else if (method.equals("GET") && (path.equals("/") || path.equals("/index.html"))) {
                String html;
                synchronized (LOCK) {
                    html = buildHtml(true);
                }
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
                exchange.getResponseHeaders().set("Cache-Control", "no-store");
                send(exchange, 200, html.getBytes(StandardCharsets.UTF_8));
            } else if (!allowed(exchange.getRequestHeaders())) {
                empty(exchange, 403);
            } else if (method.equals("GET") && path.equals("/events")) {
                stream(exchange);
            } else if (method.equals("GET") && path.equals("/image")) {
                sendImage(exchange);
            } else if (method.equals("POST") && List.of("/send", "/answer", "/save").contains(path)) {
                Object body;
                try (InputStream in = exchange.getRequestBody()) {
                    body = Json.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                } catch (RuntimeException error) {
                    empty(exchange, 400);
                    return;
                }
                if (body instanceof Map) {
                    if (path.equals("/send")) {
                        receive((Map<?, ?>) body);
                    } else if (path.equals("/answer")) {
                        receiveAnswer((Map<?, ?>) body);
                    } else {
                        receiveSave((Map<?, ?>) body);
                    }
                }
                empty(exchange, 204);
            } else {
                empty(exchange, 404);
            }
        } finally {
            exchange.close();
        }
    }

    /** Only the app's own page may talk to the program: the live page or the saved index.html file. */
    private static boolean allowed(Headers headers) {
        String origin = headers.getFirst("Origin");
        String site = headers.getFirst("Sec-Fetch-Site");
        if ("null".equals(origin)) {
            return true;
        }
        if (site != null) {
            return site.equals("same-origin") || site.equals("none");
        }
        return origin == null || origin.replaceFirst("^https?://", "").equals(headers.getFirst("Host"));
    }

    private static void cors(HttpExchange exchange) {
        if ("null".equals(exchange.getRequestHeaders().getFirst("Origin"))) {
            Headers headers = exchange.getResponseHeaders();
            headers.set("Access-Control-Allow-Origin", "null");
            headers.set("Access-Control-Allow-Headers", "Content-Type");
            headers.set("Access-Control-Allow-Private-Network", "true");
        }
    }

    private static void empty(HttpExchange exchange, int status) throws IOException {
        exchange.sendResponseHeaders(status, -1);
    }

    private static void send(HttpExchange exchange, int status, byte[] body) throws IOException {
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    /** Server-sent events: pushes changes to the browser as they happen. */
    private static void stream(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, 0);
        BlockingQueue<Object> client = addClient();
        try (OutputStream out = exchange.getResponseBody()) {
            out.write("retry: 1000\n\n".getBytes(StandardCharsets.UTF_8));
            out.flush();
            while (true) {
                Object first = client.poll(1, TimeUnit.SECONDS);
                if (first == null) {
                    out.write(": ping\n\n".getBytes(StandardCharsets.UTF_8));
                    out.flush();
                    continue;
                }
                List<Object> messages = new ArrayList<>();
                messages.add(first);
                client.drainTo(messages);
                out.write(("data: " + Json.write(messages) + "\n\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
            }
        } catch (IOException | InterruptedException error) {
            // The browser tab closed.
        } finally {
            synchronized (LOCK) {
                CLIENTS.remove(client);
                lastSeen = System.currentTimeMillis();
            }
        }
    }

    /** Downloads an internet image for the browser when the image's site will not share it with the page. */
    private static void sendImage(HttpExchange exchange) throws IOException {
        String src = null;
        String query = exchange.getRequestURI().getRawQuery();
        if (query != null) {
            for (String part : query.split("&")) {
                if (part.startsWith("id=")) {
                    try {
                        int imageId = Integer.parseInt(URLDecoder.decode(part.substring(3), StandardCharsets.UTF_8));
                        synchronized (LOCK) {
                            src = IMAGES.get(imageId);
                        }
                    } catch (NumberFormatException error) {
                        src = null;
                    }
                }
            }
        }
        if (src == null || !isUrl(src)) {
            empty(exchange, 404);
            return;
        }
        Object[] download;
        try {
            download = ImageFile.download(src);
        } catch (EasyAppException error) {
            System.out.println(error.getMessage());
            empty(exchange, 502);
            return;
        }
        exchange.getResponseHeaders().set("Content-Type", (String) download[1]);
        send(exchange, 200, (byte[]) download[0]);
    }

    private static String liveUrl() {
        return "http://localhost:" + port + "/";
    }

    private static void openBrowser() {
        // Give a tab left open from an earlier run a moment to reconnect first.
        sleep(1500);
        synchronized (LOCK) {
            if (!CLIENTS.isEmpty()) {
                return;
            }
        }
        String url = liveUrl();
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        List<String[]> commands = new ArrayList<>();
        if (os.contains("win")) {
            commands.add(new String[] {"rundll32", "url.dll,FileProtocolHandler", url});
        } else if (os.contains("mac")) {
            commands.add(new String[] {"open", url});
        } else {
            commands.add(new String[] {"xdg-open", url});
            commands.add(new String[] {"wslview", url});
            commands.add(new String[] {"cmd.exe", "/c", "start", url});
        }
        for (String[] command : commands) {
            try {
                Process process = new ProcessBuilder(command)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
                if (process.waitFor() == 0) {
                    return;
                }
            } catch (IOException error) {
                // Try the next way of opening a browser.
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /** Saves what the app looks like to index.html, in the folder your program runs from. */
    private static void writeHtml() {
        if (!loaded) {
            return;
        }
        String html;
        synchronized (LOCK) {
            html = buildHtml(false);
        }
        Path path = outDir.resolve(HTML_FILE);
        Path temp = outDir.resolve(HTML_FILE + ".tmp");
        try {
            Files.writeString(temp, html, StandardCharsets.UTF_8);
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            System.out.println("Easy App could not write " + path + ": " + error.getMessage());
        }
    }

    private static String buildHtml(boolean live) {
        String serverUrl = live ? "" : server == null ? null : "http://localhost:" + port;
        Map<String, Object> data = map(
            "config", map("server", serverUrl, "keys", KEY_KEYSYMS, "chars", CHAR_KEYSYMS, "version", VERSION),
            "scene", snapshot(!live));
        return HTML_TEMPLATE.replace("__EASY_APP_DATA__", Json.write(data).replace("<", "\\u003c"));
    }

    /** A tiny JSON reader and writer, so Easy App does not need any libraries. */
    private static final class Json {
        static String write(Object value) {
            StringBuilder out = new StringBuilder();
            write(out, value);
            return out.toString();
        }

        private static void write(StringBuilder out, Object value) {
            if (value == null) {
                out.append("null");
            } else if (value instanceof String) {
                writeString(out, (String) value);
            } else if (value instanceof Boolean || value instanceof Integer || value instanceof Long) {
                out.append(value);
            } else if (value instanceof Number) {
                double number = ((Number) value).doubleValue();
                out.append(Double.isFinite(number) ? String.valueOf(number) : "null");
            } else if (value instanceof Map) {
                out.append('{');
                boolean first = true;
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                    if (!first) {
                        out.append(',');
                    }
                    first = false;
                    writeString(out, String.valueOf(entry.getKey()));
                    out.append(':');
                    write(out, entry.getValue());
                }
                out.append('}');
            } else if (value instanceof Collection) {
                out.append('[');
                boolean first = true;
                for (Object item : (Collection<?>) value) {
                    if (!first) {
                        out.append(',');
                    }
                    first = false;
                    write(out, item);
                }
                out.append(']');
            } else {
                writeString(out, value.toString());
            }
        }

        private static void writeString(StringBuilder out, String text) {
            out.append('"');
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                switch (c) {
                    case '"': out.append("\\\""); break;
                    case '\\': out.append("\\\\"); break;
                    case '\n': out.append("\\n"); break;
                    case '\r': out.append("\\r"); break;
                    case '\t': out.append("\\t"); break;
                    case '\b': out.append("\\b"); break;
                    case '\f': out.append("\\f"); break;
                    default:
                        if (c < 0x20 || c == 0x2028 || c == 0x2029) {
                            out.append(String.format("\\u%04x", (int) c));
                        } else {
                            out.append(c);
                        }
                }
            }
            out.append('"');
        }

        static Object parse(String text) {
            Json parser = new Json(text);
            parser.skipSpace();
            Object value = parser.value();
            parser.skipSpace();
            if (parser.pos != text.length()) {
                throw new IllegalArgumentException("Extra text after JSON");
            }
            return value;
        }

        private final String text;
        private int pos = 0;

        private Json(String text) {
            this.text = text;
        }

        private void skipSpace() {
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
                pos++;
            }
        }

        private char next() {
            if (pos >= text.length()) {
                throw new IllegalArgumentException("Unexpected end of JSON");
            }
            return text.charAt(pos++);
        }

        private void expect(String word) {
            if (!text.startsWith(word, pos)) {
                throw new IllegalArgumentException("Bad JSON at " + pos);
            }
            pos += word.length();
        }

        private Object value() {
            skipSpace();
            char c = text.charAt(pos);
            if (c == '{') {
                pos++;
                Map<String, Object> map = new LinkedHashMap<>();
                skipSpace();
                if (text.charAt(pos) == '}') {
                    pos++;
                    return map;
                }
                while (true) {
                    skipSpace();
                    Object key = value();
                    if (!(key instanceof String)) {
                        throw new IllegalArgumentException("Bad JSON key at " + pos);
                    }
                    skipSpace();
                    expect(":");
                    map.put((String) key, value());
                    skipSpace();
                    char end = next();
                    if (end == '}') {
                        return map;
                    }
                    if (end != ',') {
                        throw new IllegalArgumentException("Bad JSON at " + pos);
                    }
                }
            }
            if (c == '[') {
                pos++;
                List<Object> list = new ArrayList<>();
                skipSpace();
                if (text.charAt(pos) == ']') {
                    pos++;
                    return list;
                }
                while (true) {
                    list.add(value());
                    skipSpace();
                    char end = next();
                    if (end == ']') {
                        return list;
                    }
                    if (end != ',') {
                        throw new IllegalArgumentException("Bad JSON at " + pos);
                    }
                }
            }
            if (c == '"') {
                pos++;
                StringBuilder out = new StringBuilder();
                while (true) {
                    char ch = next();
                    if (ch == '"') {
                        return out.toString();
                    }
                    if (ch != '\\') {
                        out.append(ch);
                        continue;
                    }
                    char escape = next();
                    switch (escape) {
                        case 'n': out.append('\n'); break;
                        case 'r': out.append('\r'); break;
                        case 't': out.append('\t'); break;
                        case 'b': out.append('\b'); break;
                        case 'f': out.append('\f'); break;
                        case 'u':
                            out.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16));
                            pos += 4;
                            break;
                        default: out.append(escape);
                    }
                }
            }
            if (text.startsWith("true", pos)) {
                pos += 4;
                return true;
            }
            if (text.startsWith("false", pos)) {
                pos += 5;
                return false;
            }
            if (text.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            int start = pos;
            while (pos < text.length() && "+-0123456789.eE".indexOf(text.charAt(pos)) >= 0) {
                pos++;
            }
            return Double.parseDouble(text.substring(start, pos));
        }
    }

    // The page below is made from page/page.html by page/sync_page.py.
    private static final String HTML_TEMPLATE = """
<!DOCTYPE html>
<!-- Made with Easy App - https://easy-app.joemazzone.net/ -->
<!-- This file is rewritten every time your program runs. -->
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Easy App</title>
<link rel="icon" href="data:,">
<style>
  :root { --blue: #07649E; --ink: #1d2733; --line: #aab4bf; }
  * { box-sizing: border-box; }
  body { margin: 0; min-height: 100vh; color: var(--ink);
         font: 12pt/1.4 system-ui, -apple-system, "Segoe UI", Roboto, Arial, sans-serif; }
  .box { display: flex; flex-direction: column; min-width: 0; }
  .grid { display: grid; align-items: center; max-width: 100%; }
  [data-widget] { max-width: 100%; }
  [data-widget].off { display: none !important; }
  button, input, select, textarea { font: inherit; }
  .label { white-space: pre-wrap; overflow-wrap: anywhere; }
  .label.filled { padding: 4px 10px; border-radius: 6px; }
  .label img, .button img { display: block; margin: 0 auto; max-width: 100%; object-fit: contain; }
  .button { color: #fff; background: var(--blue); border: 0; border-radius: 8px; padding: 8px 16px;
            font-weight: 600; cursor: pointer; white-space: pre-wrap; }
  .button.picture { padding: 4px; background: transparent; color: inherit; }
  .button:hover:enabled { filter: brightness(1.12); }
  .button:active:enabled { transform: translateY(1px); }
  .field { color: var(--ink); background: #fff; border: 1px solid var(--line); border-radius: 8px; padding: 7px 10px; }
  input.field, select.field { width: 220px; }
  select.dropdown { width: auto; }
  textarea.field { width: 360px; height: 160px; }
  select.list { height: 180px; padding: 4px; }
  select.list option { padding: 4px 8px; border-radius: 4px; }
  .choice { display: flex; align-items: center; gap: 8px; cursor: pointer; }
  .choice input { width: 18px; height: 18px; margin: 0; flex: none; accent-color: var(--blue); }
  .radios { display: flex; flex-direction: column; gap: 6px; }
  .slider { display: flex; align-items: center; gap: 10px; width: 260px; }
  .slider input { flex: 1; min-width: 0; margin: 0; accent-color: var(--blue); }
  .slider output { min-width: 2.5em; text-align: right; font-variant-numeric: tabular-nums; }
  .slider.vertical { flex-direction: column; width: auto; height: 220px; }
  .slider.vertical input { writing-mode: vertical-lr; direction: rtl; min-height: 0; }
  .slider.vertical output { text-align: center; }
  .canvas { display: block; flex: none; height: auto; touch-action: none; user-select: none; -webkit-user-select: none; }
  :disabled { cursor: not-allowed; }
  .button:disabled, .field:disabled, .choice:has(:disabled), .slider:has(:disabled) { opacity: .5; }
  :focus-visible { outline: 3px solid #5bb1e6; outline-offset: 2px; }
  dialog { width: min(420px, calc(100vw - 32px)); padding: 20px; border: 0; border-radius: 12px; color: var(--ink);
           background: #fff; box-shadow: 0 12px 40px rgba(0,0,0,.35); font-size: 12pt; }
  dialog::backdrop { background: rgba(15,25,35,.45); }
  dialog h2 { margin: 0 0 8px; font-size: 14pt; line-height: 1.3; }
  dialog p { margin: 0 0 16px; white-space: pre-wrap; overflow-wrap: anywhere; }
  dialog.warning { border-top: 6px solid #e0a100; }
  dialog.error { border-top: 6px solid #E32636; }
  dialog input { width: 100% !important; }
  dialog .problem { min-height: 1.4em; margin: 6px 0 8px; color: #b3131f; font-size: 11pt; }
  dialog .buttons { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 8px; }
  dialog .second { color: var(--ink); background: #e3e8ed; }
  #offline { position: fixed; left: 50%; bottom: 16px; transform: translateX(-50%); padding: 8px 16px; border-radius: 999px;
             color: #fff; background: var(--ink); font-size: 11pt; box-shadow: 0 2px 10px rgba(0,0,0,.3); }
</style>
</head>
<body>
<main id="app" class="box"></main>
<div id="offline" role="status" hidden>Your program is not running. Run it again to use this app.</div>
<script type="application/json" id="easy-app-data">__EASY_APP_DATA__</script>
<script>
(function () {
  "use strict";
  const NS = "http://www.w3.org/2000/svg";
  const DATA = JSON.parse(document.getElementById("easy-app-data").textContent);
  const CFG = DATA.config;
  const APP = 0;             // the target number of events set up for the whole app
  const $ = (id) => document.getElementById(id);

  let scene = { run: null, events: [], images: {}, app: {} };
  let live = false;
  const boxes = new Map();   // app or frame id -> { node, grid, app or frame settings }
  const widgets = new Map(); // widget id -> { data, node, rev, ... }
  const boards = new Map();  // canvas id -> { node, background, layer, shapes, nodes, topId }
  const shapeBoards = new Map(); // shape id -> its board
  const imageSizes = {};     // image id -> [width, height]
  const imageLoads = {};     // image id -> Promise
  const dialogs = new Map(); // token -> dialog element

  function el(tag, attrs) {
    const node = document.createElementNS(NS, tag);
    for (const key in attrs) {
      if (attrs[key] !== null && attrs[key] !== undefined) node.setAttribute(key, attrs[key]);
    }
    return node;
  }

  // ---------- Drawing ----------

  function strokeAttrs(s) {
    const on = s.stroke && s.stroke !== "none" && s.strokeWidth > 0;
    return {
      stroke: on ? s.stroke : "none",
      "stroke-width": on ? s.strokeWidth : null,
      "stroke-dasharray": on && s.dash ? s.dash.join(" ") : null,
    };
  }

  function arcPath(s) {
    const { cx, cy, rx, ry, start, extent } = s;
    if (extent === 0 || rx <= 0 || ry <= 0) return null;
    if (Math.abs(extent) >= 360) {
      return `M ${cx - rx} ${cy} A ${rx} ${ry} 0 1 0 ${cx + rx} ${cy} A ${rx} ${ry} 0 1 0 ${cx - rx} ${cy} Z`;
    }
    // Like Tkinter: angles start at 3 o'clock and positive sweeps go counterclockwise.
    const at = (deg) => [cx + rx * Math.cos(deg * Math.PI / 180), cy - ry * Math.sin(deg * Math.PI / 180)];
    const [x1, y1] = at(start), [x2, y2] = at(start + extent);
    const large = Math.abs(extent) > 180 ? 1 : 0, sweep = extent > 0 ? 0 : 1;
    const curve = `A ${rx} ${ry} 0 ${large} ${sweep} ${x2} ${y2}`;
    if (s.style === "pieslice") return `M ${cx} ${cy} L ${x1} ${y1} ${curve} Z`;
    if (s.style === "chord") return `M ${x1} ${y1} ${curve} Z`;
    return `M ${x1} ${y1} ${curve}`;
  }

  function arrowHead(tip, from, size) {
    // Returns [arrow polygon points, where the line should stop].
    const dx = tip[0] - from[0], dy = tip[1] - from[1];
    const len = Math.hypot(dx, dy) || 1, ux = dx / len, uy = dy / len;
    const back = Math.min(size, len);
    const base = [tip[0] - ux * back, tip[1] - uy * back];
    const half = size * 0.45;
    const pts = [tip, [base[0] - uy * half, base[1] + ux * half], [base[0] + uy * half, base[1] - ux * half]];
    return [pts.map((p) => p.join(",")).join(" "), base];
  }

  function buildLine(s, g) {
    const pts = [];
    for (let i = 0; i + 1 < s.points.length; i += 2) pts.push([s.points[i], s.points[i + 1]]);
    if (pts.length < 2) return;
    const size = Math.max(10, s.width * 3);
    const heads = [];
    if (s.arrowEnd) {
      const [poly, base] = arrowHead(pts[pts.length - 1], pts[pts.length - 2], size);
      heads.push(poly); pts[pts.length - 1] = base;
    }
    if (s.arrowStart) {
      const [poly, base] = arrowHead(pts[0], pts[1], size);
      heads.push(poly); pts[0] = base;
    }
    const round = s.style !== "cut";
    g.append(el("polyline", {
      points: pts.map((p) => p.join(",")).join(" "), fill: "none", stroke: s.color, "stroke-width": s.width,
      "stroke-linecap": round ? "round" : "butt", "stroke-linejoin": round ? "round" : "bevel",
      "stroke-dasharray": s.dash ? s.dash.join(" ") : null,
    }));
    for (const poly of heads) g.append(el("polygon", { points: poly, fill: s.color }));
  }

  function buildText(s, g) {
    const decorations = [s.underline && "underline", s.strike && "line-through"].filter(Boolean).join(" ");
    const text = el("text", {
      x: s.x, y: s.y, fill: s.color, "font-family": s.font,
      "font-size": s.size < 0 ? -s.size + "px" : s.size + "pt",
      "font-weight": s.bold ? "bold" : null, "font-style": s.italic ? "italic" : null,
      "text-decoration": decorations || null, "text-anchor": "middle", "dominant-baseline": "central",
      style: "white-space: pre",
    });
    const lines = String(s.text).split("\\n");
    if (lines.length === 1) {
      text.textContent = lines[0];
    } else {
      lines.forEach((line, i) => {
        const span = el("tspan", { x: s.x, dy: i === 0 ? -(lines.length - 1) * 0.6 + "em" : "1.2em" });
        span.textContent = line;
        text.append(span);
      });
    }
    g.append(text);
  }

  function transformOf(s) {
    const transform = [];
    if (s.offset[0] || s.offset[1]) transform.push(`translate(${s.offset[0]} ${s.offset[1]})`);
    if (s.angle) transform.push(`rotate(${s.angle} ${s.anchor[0]} ${s.anchor[1]})`);
    return transform.join(" ");
  }

  function build(s, images) {
    const g = el("g", { "data-id": s.id, transform: transformOf(s) || null, display: s.visible ? null : "none" });
    if (s.kind === "polygon") {
      const points = [];
      for (let i = 0; i + 1 < s.points.length; i += 2) points.push(s.points[i] + "," + s.points[i + 1]);
      g.append(el("polygon", Object.assign({ points: points.join(" "), fill: s.fill }, strokeAttrs(s))));
    } else if (s.kind === "ellipse") {
      g.append(el("ellipse", Object.assign({ cx: s.cx, cy: s.cy, rx: s.rx, ry: s.ry, fill: s.fill }, strokeAttrs(s))));
    } else if (s.kind === "arc") {
      const d = arcPath(s);
      if (d) g.append(el("path", Object.assign({ d: d, fill: s.fill }, strokeAttrs(s))));
    } else if (s.kind === "line") {
      buildLine(s, g);
    } else if (s.kind === "text") {
      buildText(s, g);
    } else if (s.kind === "image") {
      const size = imageSizes[s.img], src = images[s.img];
      if (size && src) {
        g.append(el("image", { href: src, x: s.x - size[0] / 2, y: s.y - size[1] / 2, width: size[0], height: size[1] }));
      }
    }
    return g;
  }

  // Moves a picture that is already on the canvas, so sprites do not flicker while they are animated.
  function updateImage(g, s) {
    const picture = g.firstChild, size = imageSizes[s.img], src = scene.images[s.img];
    if (!picture || !size || !src) return false;
    if (picture.getAttribute("href") !== src) picture.setAttribute("href", src);
    const place = { x: s.x - size[0] / 2, y: s.y - size[1] / 2, width: size[0], height: size[1] };
    for (const key in place) picture.setAttribute(key, place[key]);
    g.setAttribute("transform", transformOf(s));
    if (s.visible) g.removeAttribute("display"); else g.setAttribute("display", "none");
    return true;
  }

  function loadImage(id, src) {
    if (!imageLoads[id]) {
      imageLoads[id] = new Promise((resolve) => {
        const img = new Image();
        img.onload = () => {
          imageSizes[id] = [img.naturalWidth || 150, img.naturalHeight || 150];
          for (const board of boards.values()) {
            for (const s of board.shapes.values()) if (s.kind === "image" && s.img == id) draw(board, s);
          }
          resolve();
        };
        img.onerror = () => resolve();
        img.src = src;
      });
    }
    return imageLoads[id];
  }

  function draw(board, s) {
    const old = board.nodes.get(s.id);
    if (old && s.kind === "image" && updateImage(old, s)) return;
    const node = build(s, scene.images);
    if (old) {
      old.replaceWith(node);
    } else {
      // Shapes stay in the order they were made, like layers.
      let before = null;
      if (s.id < board.topId) {
        for (const [id, other] of board.nodes) if (id > s.id && (!before || id < Number(before.dataset.id))) before = other;
      }
      board.topId = Math.max(board.topId, s.id);
      board.layer.insertBefore(node, before);
    }
    board.nodes.set(s.id, node);
  }

  function putShape(canvasId, s) {
    const board = boards.get(canvasId);
    if (!board) return;
    board.shapes.set(s.id, s);
    shapeBoards.set(s.id, board);
    draw(board, s);
  }

  function eraseShape(id) {
    const board = shapeBoards.get(id);
    if (!board) return;
    const node = board.nodes.get(id);
    if (node) node.remove();
    board.nodes.delete(id);
    board.shapes.delete(id);
    shapeBoards.delete(id);
  }

  // ---------- Widgets ----------

  function make(tag, className, children) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    node.append(...(children || []));
    return node;
  }

  const px = (value) => (value === null || value === undefined ? "" : value + "px");

  // Picks dark or light text, whichever is easier to read on a background color.
  const probe = document.createElement("canvas").getContext("2d", { willReadFrequently: true });
  const inks = {};
  function ink(color) {
    if (!inks[color]) {
      probe.fillStyle = "#fff";
      probe.fillRect(0, 0, 1, 1);
      probe.fillStyle = color;
      probe.fillRect(0, 0, 1, 1);
      const [r, g, b] = [...probe.getImageData(0, 0, 1, 1).data].map((v) => (v /= 255) <= 0.04045 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4);
      inks[color] = 0.2126 * r + 0.7152 * g + 0.0722 * b > 0.22 ? "#1d2733" : "#ffffff";
    }
    return inks[color];
  }

  // Shows an optional picture and text inside a Label or Button.
  function face(item, w) {
    if (w.image !== null) {
      if (!item.img) { item.img = make("img"); item.img.alt = ""; item.node.prepend(item.img); }
      const src = scene.images[w.image];
      if (item.img.src !== src) item.img.src = src;
      item.img.alt = w.text ? "" : "picture";
      item.img.style.width = px(w.width);
      item.img.style.height = px(w.height);
    } else if (item.img) {
      item.img.remove();
      item.img = null;
    }
    item.words.textContent = w.text;
  }

  function options(select, w) {
    const nodes = w.options.map((text, i) => new Option(text, i));
    if (w.placeholder !== undefined) {
      const first = new Option(w.placeholder, -1);
      first.hidden = first.disabled = true;
      nodes.unshift(first);
    }
    select.replaceChildren(...nodes);
    select.value = String(w.value);
  }

  const use = (item, value, coalesce, e) => {
    const ev = e ? { x: Math.round(e.offsetX || 0), y: Math.round(e.offsetY || 0), x_root: Math.round(e.screenX || 0), y_root: Math.round(e.screenY || 0) } : {};
    send({ type: "use", target: item.data.id, rev: item.rev, value: value, event: ev, coalesce: coalesce });
  };
  // After a mouse click the keyboard goes back to the app, so the space bar and arrow keys can control a game.
  let usingMouse = false;
  const letGo = (node) => { if (usingMouse) node.blur(); };

  // For each kind of widget: how to make it, and how to show new values from Python.
  // "value" only runs when Python changed the value, so it never erases what is being typed.
  const KINDS = {
    label: {
      make(item) { item.words = make("span"); return make("div", "label", [item.words]); },
      update(item, w) {
        face(item, w);
        item.node.classList.toggle("filled", w.style.background !== null || w.style.borderWidth > 0);
      },
    },
    button: {
      make(item) {
        item.words = make("span");
        const node = make("button", "button", [item.words]);
        node.type = "button";
        node.addEventListener("click", (e) => { use(item, null, false, e); if (e.detail) node.blur(); });
        return node;
      },
      update(item, w) {
        face(item, w);
        item.node.classList.toggle("picture", w.image !== null);
      },
    },
    textbox: {
      make(item) {
        const node = make("input", "field");
        node.autocomplete = "off";
        node.addEventListener("input", () => use(item, node.value, true));
        return node;
      },
      update(item, w) { item.node.type = w.password ? "password" : "text"; item.node.placeholder = w.placeholder; },
      value(item, w) { if (item.node.value !== w.value) item.node.value = w.value; },
    },
    textarea: {
      make(item) {
        const node = make("textarea", "field");
        node.addEventListener("input", () => use(item, node.value, true));
        return node;
      },
      update(item, w) { item.node.placeholder = w.placeholder; },
      value(item, w) {
        if (item.node.value === w.value) return;
        const atEnd = item.node.scrollTop + item.node.clientHeight >= item.node.scrollHeight - 4;
        item.node.value = w.value;
        if (atEnd) item.node.scrollTop = item.node.scrollHeight;
      },
    },
    checkbox: {
      make(item) {
        item.input = make("input");
        item.input.type = "checkbox";
        item.words = make("span");
        item.input.addEventListener("change", () => { use(item, item.input.checked, false); letGo(item.input); });
        return make("label", "choice", [item.input, item.words]);
      },
      update(item, w) { item.words.textContent = w.text; },
      value(item, w) { item.input.checked = w.value; },
    },
    radios: {
      make() { const node = make("div", "radios"); node.setAttribute("role", "radiogroup"); return node; },
      value(item, w) {
        item.node.replaceChildren(...w.options.map((text, i) => {
          const input = make("input");
          input.type = "radio";
          input.name = "radios-" + w.id;
          input.checked = i === w.value;
          input.addEventListener("change", () => { use(item, i, false); letGo(input); });
          return make("label", "choice", [input, make("span", "", [text])]);
        }));
      },
    },
    dropdown: {
      make(item) {
        const node = make("select", "field dropdown");
        node.addEventListener("change", () => { use(item, Number(node.value), false); letGo(node); });
        return node;
      },
      value(item, w) { options(item.node, w); },
    },
    listbox: {
      make(item) {
        const node = make("select", "field list");
        node.size = 8;
        node.addEventListener("change", () => { use(item, node.selectedIndex, false); letGo(node); });
        return node;
      },
      value(item, w) {
        const top = item.node.scrollTop, longer = w.options.length > item.node.length && item.node.length > 0;
        options(item.node, w);
        item.node.selectedIndex = w.value;
        item.node.scrollTop = longer && w.value < 0 ? item.node.scrollHeight : top;
      },
    },
    slider: {
      make(item) {
        item.input = make("input");
        item.input.type = "range";
        item.output = make("output");
        item.input.addEventListener("input", () => { item.output.textContent = item.input.value; use(item, Number(item.input.value), true); });
        item.input.addEventListener("change", () => letGo(item.input));
        return make("div", "slider", [item.input, item.output]);
      },
      update(item, w) {
        item.node.classList.toggle("vertical", w.vertical);
        item.output.hidden = !w.showValue;
      },
      value(item, w) {
        Object.assign(item.input, { min: w.start, max: w.end, step: w.step });
        item.input.value = w.value;
        item.output.textContent = w.value;
      },
    },
    frame: {
      make(item) { const node = make("div", "box"); boxes.set(item.data.id, { node: node, grid: null, settings: item.data }); return node; },
      update(item, w) { setBox(boxes.get(w.id), w); for (const box of boxes.values()) arrange(box); },
    },
    canvas: {
      make(item) {
        const node = el("svg", { class: "canvas", role: "img" });
        const background = el("rect", { x: 0, y: 0 }), layer = el("g", {});
        node.append(background, layer);
        boards.set(item.data.id, { node, background, layer, shapes: new Map(), nodes: new Map(), topId: 0 });
        return node;
      },
      update(item, w) {
        const board = boards.get(w.id);
        board.width = w.width;
        board.height = w.height;
        item.node.setAttribute("viewBox", `0 0 ${w.width} ${w.height}`);
        board.background.setAttribute("width", w.width);
        board.background.setAttribute("height", w.height);
        board.background.setAttribute("fill", w.color);
        for (const shape of w.shapes || []) putShape(w.id, shape);
      },
    },
  };

  function putWidget(w) {
    let item = widgets.get(w.id);
    if (!item) {
      item = { data: w, rev: null };
      item.node = KINDS[w.kind].make(item);
      item.node.dataset.widget = w.id;
      widgets.set(w.id, item);
    }
    item.data = w;
    if (KINDS[w.kind].update) KINDS[w.kind].update(item, w);
    if (item.rev !== w.rev) {
      item.rev = w.rev;
      if (KINDS[w.kind].value) KINDS[w.kind].value(item, w);
    }
    for (const control of [item.node, ...item.node.querySelectorAll(":scope > input, :scope > label > input")]) {
      if ("disabled" in control) control.disabled = !w.enabled;
    }
    item.node.classList.toggle("off", !w.visible);
    dress(item, w);
    place(item, w);
  }

  function dress(item, w) {
    const s = item.node.style, look = w.style;
    s.color = look.color || (look.background ? ink(look.background) : "");
    s.background = look.background || "";
    s.fontFamily = look.font ? `"${look.font.replace(/["\\\\]/g, "")}", system-ui, sans-serif` : "";
    s.fontSize = look.size === null ? "" : look.size + "pt";
    s.fontWeight = look.bold ? "bold" : "";
    s.fontStyle = look.italic ? "italic" : "";
    s.textDecoration = look.underline ? "underline" : "";
    s.border = look.borderWidth > 0 ? `${look.borderWidth}px solid ${look.borderColor}` : "";
    if (w.kind === "canvas" && look.borderWidth > 0) s.boxSizing = "content-box";
  }

  function removeWidget(id) {
    const item = widgets.get(id);
    if (!item) return;
    const board = boards.get(id);
    if (board) for (const shape of [...board.shapes.keys()]) eraseShape(shape);
    boards.delete(id);
    boxes.delete(id);
    widgets.delete(id);
    const box = item.box;
    item.node.remove();
    if (box) arrange(box);
  }

  // ---------- Layout ----------
  // The app and every frame stack their widgets from top to bottom.  Widgets with a row and column
  // share one grid, which sits in the stack where its first widget was made.

  const SIDES = { left: "start", center: "center", right: "end", stretch: "stretch" };

  // Widgets show in the order they were made.  Java's frame.add() sends a new order.
  const orderOf = (w) => (w.order === undefined ? w.id : w.order);

  function insertInOrder(parent, node, order) {
    node.dataset.order = order;
    let before = null;
    for (const child of parent.children) {
      if (child !== node && Number(child.dataset.order) > order) { before = child; break; }
    }
    if (node.parentNode !== parent || node.nextElementSibling !== before) parent.insertBefore(node, before);
  }

  function place(item, w) {
    const box = boxes.get(w.parent), last = item.box;
    if (!box) return;
    item.box = box;
    if (w.row === null) {
      insertInOrder(box.node, item.node, orderOf(w));
    } else {
      if (!box.grid) { box.grid = make("div", "grid"); insertInOrder(box.node, box.grid, orderOf(w)); }
      insertInOrder(box.grid, item.node, orderOf(w));
    }
    if (last && last !== box) arrange(last);
    arrange(box);
  }

  function setBox(box, settings) {
    box.settings = settings;
    box.node.style.gap = px(settings.spacing);
    box.node.style.padding = px(settings.padding);
    arrange(box);
  }

  // Widgets line up the way their frame does, or else the way the frame around it does.
  function sideOf(box) {
    const settings = box.settings;
    if (settings.parent === undefined || (settings.align && settings.align !== "stretch")) return settings.align;
    return sideOf(boxes.get(settings.parent));
  }

  function arrange(box) {
    const settings = box.settings, side = sideOf(box), grow = new Set();
    let last = 0;
    const each = (parent) => [...parent.children].filter((n) => n.dataset.widget).map((n) => widgets.get(Number(n.dataset.widget))).filter(Boolean);
    const members = box.grid ? each(box.grid) : [];
    for (const item of each(box.node).concat(members)) {
      const w = item.data, s = item.node.style, inGrid = w.row !== null, align = w.align || side;
      s.justifySelf = inGrid ? SIDES[align] : "";
      s.alignSelf = inGrid ? (w.kind === "frame" ? "start" : "") : SIDES[align];
      s.gridArea = inGrid ? `${w.row + 1} / ${w.column + 1} / span ${w.rowSpan} / span ${w.columnSpan}` : "";
      s.textAlign = w.kind === "label" ? (align === "stretch" ? (side === "stretch" ? "left" : side) : align) : "";
      const picture = w.image !== undefined && w.image !== null;
      s.width = w.kind === "label" && picture ? "" : px(picture ? null : w.width) || (align === "stretch" ? "100%" : "");
      s.height = w.kind === "canvas" || picture ? "" : px(w.height);
      if (inGrid) {
        last = Math.max(last, w.column + w.columnSpan);
        if (align === "stretch" && w.columnSpan === 1 && w.visible) grow.add(w.column);
      }
    }
    if (!box.grid) return;
    if (!members.length) { box.grid.remove(); box.grid = null; return; }
    insertInOrder(box.node, box.grid, Math.min(...members.map((item) => orderOf(item.data))));
    const s = box.grid.style;
    s.gap = px(settings.spacing);
    s.gridTemplateColumns = Array.from({ length: last }, (_, i) => (grow.has(i) ? "minmax(0, 1fr)" : "auto")).join(" ");
    s.alignSelf = grow.size ? "stretch" : SIDES[side];
  }

  function setApp(app) {
    scene.app = app;
    scene.events = app.events;
    document.title = app.title;
    document.body.style.background = app.background;
    document.body.style.color = ink(app.background);
    setBox(boxes.get(APP), app);
  }

  function setScene(s) {
    scene = { run: s.run, images: s.images, events: [], app: s.app };
    for (const map of [boxes, widgets, boards, shapeBoards]) map.clear();
    for (const token of [...dialogs.keys()]) closeDialog(token);
    held.clear();
    hover = [];
    press = null;
    $("app").replaceChildren();
    boxes.set(APP, { node: $("app"), grid: null, settings: s.app });
    for (const id in scene.images) loadImage(id, scene.images[id]);
    setApp(s.app);
    // Java programs can make a widget before the frame it goes in, so frames are found first.
    let waiting = s.widgets, ready;
    do {
      ready = waiting.filter((w) => boxes.has(w.parent));
      waiting = waiting.filter((w) => !boxes.has(w.parent));
      ready.forEach(putWidget);
    } while (ready.length);
  }

  function handle(msg) {
    if (msg.type === "scene") setScene(msg.scene);
    else if (msg.type === "app") setApp(msg.app);
    else if (msg.type === "widget") putWidget(msg.widget);
    else if (msg.type === "remove") removeWidget(msg.id);
    else if (msg.type === "shape") putShape(msg.canvas, msg.shape);
    else if (msg.type === "erase") eraseShape(msg.id);
    else if (msg.type === "image") { scene.images[msg.id] = msg.src; loadImage(msg.id, msg.src); }
    else if (msg.type === "focus") focusWidget(msg.id);
    else if (msg.type === "dialog") openDialog(msg);
    else if (msg.type === "dialogDone") closeDialog(msg.token);
    else if (msg.type === "download") download(msg);
    else if (msg.type === "save") toPNG(msg).then((data) => post("/save", { token: msg.token, data: data }));
  }

  function focusWidget(id) {
    const item = widgets.get(id);
    if (item) (item.input || item.node.querySelector("input") || item.node).focus();
  }

  // ---------- Dialogs and files ----------

  function closeDialog(token) {
    const node = dialogs.get(token);
    if (node) { dialogs.delete(token); node.close(); node.remove(); }
  }

  function openDialog(msg) {
    if (dialogs.has(msg.token)) return;
    releaseKeys();
    const node = make("dialog", msg.style), form = make("form");
    const text = make("p", "", [msg.text]);
    text.id = "dialog-text-" + msg.token;
    node.setAttribute("aria-describedby", text.id);
    if (msg.title) form.append(make("h2", "", [msg.title]));
    form.append(text);
    const problem = make("div", "problem");
    problem.setAttribute("role", "alert");
    let input = null;
    if (msg.input) {
      input = make("input", "field");
      input.setAttribute("aria-labelledby", text.id);
      if (msg.input === "file") { input.type = "file"; input.accept = msg.accept; }
      else { input.value = msg.value; input.autocomplete = "off"; }
      input.addEventListener("input", () => { problem.textContent = ""; });
      form.append(input, problem);
    }
    const answer = (value) => { post("/answer", { run: scene.run, token: msg.token, answer: value }).catch(() => {}); closeDialog(msg.token); };

    // Sends the first button's answer once what was typed makes sense.
    async function accept() {
      if (!input) return answer({ button: msg.buttons[0] });
      if (msg.input === "file") {
        const file = input.files[0];
        if (!file) { problem.textContent = "Please choose a file."; return; }
        const data = await blobToDataURL(file);
        return answer({ button: msg.buttons[0], name: file.name, data: data.slice(data.indexOf(",") + 1) });
      }
      const typed = input.value.trim(), number = Number(typed);
      if (msg.input === "integer" && !/^[+-]?\\d+$/.test(typed)) problem.textContent = "Please type a whole number.";
      else if (msg.input === "float" && !/^[+-]?(\\d+\\.?\\d*|\\.\\d+)$/.test(typed)) problem.textContent = "Please type a number.";
      else if (msg.input !== "text" && msg.min !== null && number < msg.min) problem.textContent = `Please type a number that is ${msg.min} or more.`;
      else if (msg.input !== "text" && msg.max !== null && number > msg.max) problem.textContent = `Please type a number that is ${msg.max} or less.`;
      else return answer({ button: msg.buttons[0], value: msg.input === "text" ? input.value : typed });
      input.focus();
    }

    const buttons = make("div", "buttons", msg.buttons.map((label, i) => {
      const button = make("button", i ? "button second" : "button", [label]);
      button.type = i ? "button" : "submit";
      if (i) button.addEventListener("click", () => answer({ button: label }));
      return button;
    }));
    form.append(buttons);
    form.addEventListener("submit", (e) => { e.preventDefault(); accept(); });
    node.addEventListener("cancel", (e) => { e.preventDefault(); answer({ button: null }); });
    node.append(form);
    document.body.append(node);
    dialogs.set(msg.token, node);
    node.showModal();
    (input || buttons.firstChild).focus();
    if (input && msg.input !== "file") input.select();
  }

  function download(msg) {
    const bytes = Uint8Array.from(atob(msg.data), (c) => c.charCodeAt(0));
    const link = make("a");
    link.download = msg.name;
    link.href = URL.createObjectURL(new Blob([bytes]));
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 10000);
  }

  // ---------- Talking to your program ----------

  function post(path, body) {
    return fetch(CFG.server + path, { method: "POST", headers: { "Content-Type": "text/plain" }, body: JSON.stringify(body) });
  }

  const outbox = [];
  let sending = false;

  function send(item) {
    if (!live) return;
    // Only the newest mouse movement or typing matters if the program is still busy.
    for (let i = outbox.length - 1; item.coalesce && i >= 0 && outbox[i].coalesce; i--) {
      const old = outbox[i];
      if (old.type === item.type && old.target === item.target && old.index === item.index) { outbox.splice(i, 1); break; }
    }
    outbox.push(item);
    pump();
  }

  async function pump() {
    if (sending) return;
    sending = true;
    while (outbox.length) {
      const items = outbox.splice(0);
      try {
        await post("/send", { run: scene.run, items: items });
      } catch (err) { /* The program stopped; the page will say so. */ }
    }
    sending = false;
  }

  function setLive(on) {
    live = on;
    $("offline").hidden = on;
  }

  function connect() {
    if (CFG.server === null || !window.EventSource) { setLive(false); return; }
    const source = new EventSource(CFG.server + "/events");
    source.onopen = () => setLive(true);
    source.onerror = () => {
      setLive(false);
      if (source.readyState === EventSource.CLOSED) setTimeout(connect, 1000);
    };
    source.onmessage = (m) => { for (const msg of JSON.parse(m.data)) handle(msg); };
  }

  // ---------- Events ----------
  // An event happens to a shape, then its canvas, then any frames around it, then the whole app.

  const BUTTON_MASK = { 1: 1, 2: 4, 3: 2 };
  let hover = [], press = null, lastMouse = { clientX: 0, clientY: 0, screenX: 0, screenY: 0 };
  const clicks = { count: 0, time: 0, x: 0, y: 0, num: 0 };
  const held = new Map();   // keys that are down now

  function bindings(id) {
    if (id === APP) return scene.events;
    const board = shapeBoards.get(id);
    if (board) return board.shapes.get(id).events;
    const item = widgets.get(id);
    return item ? item.data.events : [];
  }

  function chainFrom(node) {
    const chain = [];
    if (!node || !node.closest || node.closest("dialog")) return chain;
    const shape = node.closest("[data-id]");
    if (shape) chain.push(Number(shape.dataset.id));
    for (let w = node.closest("[data-widget]"); w; w = w.parentElement.closest("[data-widget]")) chain.push(Number(w.dataset.widget));
    chain.push(APP);
    return chain;
  }

  function pointOn(id, e) {
    if (id === APP) return { x: Math.round(e.clientX), y: Math.round(e.clientY) };
    const board = shapeBoards.get(id) || boards.get(id);
    if (board) {
      const matrix = board.layer.getScreenCTM();
      if (!matrix) return { x: 0, y: 0 };
      const p = new DOMPoint(e.clientX, e.clientY).matrixTransform(matrix.inverse());
      return { x: Math.round(p.x), y: Math.round(p.y) };
    }
    const item = widgets.get(id);
    if (!item) return { x: 0, y: 0 };
    const edge = item.node.getBoundingClientRect();
    return { x: Math.round(e.clientX - edge.left), y: Math.round(e.clientY - edge.top) };
  }

  function modsOk(spec, e) {
    return spec.m.every((m) => ({ Shift: e.shiftKey, Control: e.ctrlKey, Alt: e.altKey, Meta: e.metaKey })[m]);
  }

  function fire(targets, test, mouse, extra, coalesce) {
    let count = 0;
    for (const target of targets) {
      bindings(target).forEach((spec, index) => {
        if (!test(spec)) return;
        const ev = Object.assign(pointOn(target, mouse), { x_root: Math.round(mouse.screenX), y_root: Math.round(mouse.screenY) }, extra);
        send({ type: "event", target, index, event: ev, coalesce });
        count++;
      });
    }
    return count;
  }

  function updateHover(e, node) {
    const chain = chainFrom(node), old = hover;
    hover = chain;
    fire(old.filter((id) => !chain.includes(id)), (s) => s.t === "leave", e);
    fire(chain.filter((id) => !old.includes(id)), (s) => s.t === "enter", e);
  }

  document.addEventListener("pointerdown", (e) => {
    usingMouse = true;
    const chain = chainFrom(e.target);
    if (!chain.length) return;
    const board = e.target.closest(".canvas");
    if (board) board.setPointerCapture(e.pointerId);
    const num = e.button + 1, now = performance.now();
    const again = num === clicks.num && now - clicks.time < 400 && Math.abs(e.clientX - clicks.x) < 5 && Math.abs(e.clientY - clicks.y) < 5;
    Object.assign(clicks, { count: again ? clicks.count + 1 : 1, time: now, x: e.clientX, y: e.clientY, num: num });
    press = chain;
    const buttonOk = (s) => (s.b === 0 || s.b === num) && modsOk(s, e);
    for (const target of chain) {
      // A double click runs the "<Double-Button-1>" handler instead of "<Button-1>" when there is one.
      const list = bindings(target);
      let kind = "down";
      if (clicks.count >= 3 && list.some((s) => s.t === "triple" && buttonOk(s))) kind = "triple";
      else if (clicks.count >= 2 && list.some((s) => s.t === "double" && buttonOk(s))) kind = "double";
      fire([target], (s) => s.t === kind && buttonOk(s), e, { num: num });
    }
  });

  document.addEventListener("pointermove", (e) => {
    lastMouse = { clientX: e.clientX, clientY: e.clientY, screenX: e.screenX, screenY: e.screenY };
    if (!press) updateHover(e, e.target);
    fire(press || hover, (s) => s.t === "move" && (!s.drag || (e.buttons & BUTTON_MASK[s.drag])) && modsOk(s, e), e, {}, true);
  });

  document.addEventListener("pointerup", (e) => {
    if (!press) return;
    const num = e.button + 1;
    fire(press, (s) => s.t === "up" && (s.b === 0 || s.b === num) && modsOk(s, e), e, { num: num });
    press = null;
    updateHover(e, document.elementFromPoint(e.clientX, e.clientY));
  });

  document.addEventListener("pointercancel", () => { press = null; });
  document.documentElement.addEventListener("pointerleave", (e) => { if (!press) updateHover(e, null); });

  document.addEventListener("wheel", (e) => {
    const count = fire(chainFrom(e.target), (s) => s.t === "wheel" && modsOk(s, e), e, { delta: Math.round(-e.deltaY) });
    if (count) e.preventDefault();
  }, { passive: false });

  document.addEventListener("contextmenu", (e) => {
    const listening = (id) => bindings(id).some((s) => s.b === 3 || s.drag === 3);
    if (e.target.closest(".canvas") || chainFrom(e.target).some(listening)) e.preventDefault();
  });

  function keysym(e) {
    if (CFG.keys[e.key]) return CFG.keys[e.key];
    if (["Shift", "Control", "Alt", "Meta"].includes(e.key)) return e.key + (e.code.endsWith("Right") ? "_R" : "_L");
    if (e.key.length === 1) return CFG.chars[e.key] || e.key;
    return e.key;
  }

  function keyChar(e) {
    if (e.key.length === 1) return e.key;
    return { Enter: "\\r", Tab: "\\t", Backspace: "\\b", Escape: "\\x1b" }[e.key] || "";
  }

  // Canvases and shapes hear every key, except while someone is typing in a widget.
  function fireKey(kind, key, e, typing) {
    const targets = [];
    if (!typing) {
      for (const [id, board] of boards) {
        for (const [shapeId, s] of board.shapes) if (s.events.some((spec) => spec.t === kind)) targets.push(shapeId);
        targets.push(id);
      }
    }
    for (const id of chainFrom(document.activeElement)) if (id !== APP && !targets.includes(id)) targets.push(id);
    targets.push(APP);
    let count = 0, special = false;
    for (const target of targets) {
      // Like Tkinter, a handler for a specific key wins over a handler for every key.
      const exact = (s) => s.t === kind && s.k === key.keysym && modsOk(s, e);
      const any = (s) => s.t === kind && s.k === null && modsOk(s, e);
      const found = bindings(target).some(exact);
      special = special || found;
      count += fire([target], found ? exact : any, lastMouse, key);
    }
    return { count, special };
  }

  window.addEventListener("keydown", (e) => {
    usingMouse = false;
    if (dialogs.size || e.isComposing || !e.key) return;
    const typing = Boolean(e.target.closest && e.target.closest("input, textarea, select"));
    const key = { char: keyChar(e), keysym: keysym(e), keycode: e.keyCode };
    if (!typing) held.set(e.code, key);
    const { count, special } = fireKey("keydown", key, e, typing);
    const onButton = e.target.closest && e.target.closest("button") && (e.key === "Enter" || e.key === " ");
    if (count && !typing && !onButton && !e.ctrlKey && !e.metaKey && !/^F\\d+$/.test(e.key) && (e.key !== "Tab" || special)) e.preventDefault();
  });

  window.addEventListener("keyup", (e) => {
    if (dialogs.size || !e.key) return;
    const key = held.get(e.code), typing = !key && Boolean(e.target.closest && e.target.closest("input, textarea, select"));
    held.delete(e.code);
    fireKey("keyup", key || { char: keyChar(e), keysym: keysym(e), keycode: e.keyCode }, e, typing);
  });

  // If the page stops listening while a key is down, let the program know the key is no longer held.
  function releaseKeys() {
    for (const key of held.values()) fireKey("keyup", key, {}, false);
    held.clear();
  }

  document.addEventListener("focusin", (e) => fire(chainFrom(e.target).filter((id) => id !== APP), (s) => s.t === "focusin", lastMouse));
  document.addEventListener("focusout", (e) => fire(chainFrom(e.target).filter((id) => id !== APP), (s) => s.t === "focusout", lastMouse));
  window.addEventListener("focus", () => fire([...boards.keys(), APP], (s) => s.t === "focusin", lastMouse));
  window.addEventListener("blur", () => { releaseKeys(); fire([...boards.keys(), APP], (s) => s.t === "focusout", lastMouse); });

  // ---------- Saving a canvas as a picture ----------

  function blobToDataURL(blob) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(reader.result);
      reader.onerror = reject;
      reader.readAsDataURL(blob);
    });
  }

  async function fetchDataURL(url) {
    const response = await fetch(url);
    if (!response.ok) throw new Error(response.status);
    return blobToDataURL(await response.blob());
  }

  // A saved picture can only include internet images that are copied into it first.
  async function inlineImage(id, src) {
    if (src.startsWith("data:")) return src;
    try { return await fetchDataURL(src); } catch (err) { /* The site does not share the image with pages. */ }
    if (live) {
      try { return await fetchDataURL(CFG.server + "/image?id=" + id); } catch (err) { /* Python could not get it either. */ }
    }
    return null;
  }

  async function toPNG(s) {
    const images = {};
    const missing = [];
    await Promise.all(Object.keys(scene.images).map(async (id) => {
      if (!s.shapes.some((shape) => shape.kind === "image" && shape.img == id)) return;
      await loadImage(id, scene.images[id]);
      images[id] = await inlineImage(id, scene.images[id]);
      if (!images[id]) missing.push(scene.images[id]);
    }));
    if (missing.length) console.warn("Easy App could not include these images in the saved picture:", missing);
    const svg = el("svg", { width: s.width, height: s.height, viewBox: `0 0 ${s.width} ${s.height}` });
    svg.append(el("rect", { width: s.width, height: s.height, fill: s.color }));
    for (const shape of s.shapes) svg.append(build(shape, images));
    const img = new Image();
    img.src = "data:image/svg+xml;charset=utf-8," + encodeURIComponent(new XMLSerializer().serializeToString(svg));
    await img.decode();
    const canvas = document.createElement("canvas");
    canvas.width = s.width;
    canvas.height = s.height;
    canvas.getContext("2d").drawImage(img, 0, 0);
    return canvas.toDataURL("image/png");
  }

  setScene(DATA.scene);
  connect();
})();
</script>
</body>
</html>
""";
}

/*
MIT License
Copyright (c) 2026 Joe Mazzone

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
*/
