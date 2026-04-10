package launcher;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class AccountManager {

    private static final Path CONFIG_DIR   = Paths.get(System.getProperty("user.home", System.getProperty("user.dir", ".")), ".onyxclient");
    private static final Path SESSION_FILE = CONFIG_DIR.resolve("session.properties");

    public static void saveSession(String username, boolean premium, String version) {
        if (SafeUtils.isBlank(username)) return;
        try {
            Files.createDirectories(CONFIG_DIR);
            Properties props = loadPropsInternal();
            props.setProperty("username", username);
            props.setProperty("premium",  String.valueOf(premium));
            props.setProperty("version",  SafeUtils.safe(version, "1.8.9  — PVP Classic"));
            storeProps(props);
        } catch (Exception e) {
            System.err.println("[AccountManager] saveSession: " + e.getMessage());
        }
    }

    /** Returns [username, premium, version] or null if no session */
    public static String[] loadSession() {
        if (!Files.exists(SESSION_FILE)) return null;
        try {
            Properties props = loadPropsInternal();
            String username = props.getProperty("username", "").trim();
            if (username.isEmpty()) return null;
            return new String[]{
                username,
                props.getProperty("premium",  "false"),
                props.getProperty("version",  "1.8.9  — PVP Classic")
            };
        } catch (Exception e) {
            System.err.println("[AccountManager] loadSession: " + e.getMessage());
            return null;
        }
    }

    public static void saveBackground(String path) {
        try {
            Properties props = loadPropsInternal();
            if (path != null && !path.isBlank()) props.setProperty("background", path);
            else props.remove("background");
            storeProps(props);
        } catch (Exception e) {
            System.err.println("[AccountManager] saveBackground: " + e.getMessage());
        }
    }

    public static String loadBackground() {
        try {
            String bg = loadPropsInternal().getProperty("background");
            return (bg != null && !bg.isBlank() && Files.exists(Paths.get(bg))) ? bg : null;
        } catch (Exception e) { return null; }
    }

    public static void saveTheme(String color) {
        if (SafeUtils.isBlank(color)) return;
        try {
            Properties props = loadPropsInternal();
            props.setProperty("theme", color);
            storeProps(props);
        } catch (Exception e) {
            System.err.println("[AccountManager] saveTheme: " + e.getMessage());
        }
    }

    public static String loadTheme() {
        try {
            return SafeUtils.safe(loadPropsInternal().getProperty("theme"), "#7c3aed");
        } catch (Exception e) { return "#7c3aed"; }
    }

    public static void clearSession() {
        try { Files.deleteIfExists(SESSION_FILE); }
        catch (Exception e) { System.err.println("[AccountManager] clearSession: " + e.getMessage()); }
    }

    public static boolean hasSession() { return loadSession() != null; }

    // ─── HELPERS ──────────────────────────────────────────────────────────────

    private static Properties loadPropsInternal() {
        Properties props = new Properties();
        if (!Files.exists(SESSION_FILE)) return props;
        try (InputStream in = Files.newInputStream(SESSION_FILE)) {
            props.load(in);
        } catch (Exception ignored) {}
        return props;
    }

    private static void storeProps(Properties props) throws IOException {
        Files.createDirectories(CONFIG_DIR);
        try (OutputStream out = Files.newOutputStream(SESSION_FILE)) {
            props.store(out, "OnyxClient Session");
        }
    }
}
