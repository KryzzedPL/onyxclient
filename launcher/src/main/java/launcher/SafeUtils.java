package launcher;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Supplier;

/**
 * Utility class with safe null-checked operations used across the launcher.
 */
public final class SafeUtils {

    private SafeUtils() {}

    // ─── NULL-SAFE STRING OPS ─────────────────────────────────────────────────

    public static String safe(String s) {
        return s != null ? s : "";
    }

    public static String safe(String s, String fallback) {
        return (s != null && !s.isBlank()) ? s : fallback;
    }

    public static String trim(String s) {
        return s != null ? s.trim() : "";
    }

    public static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    // ─── NULL-SAFE ARRAY OPS ──────────────────────────────────────────────────

    public static String arrayGet(String[] arr, int idx, String fallback) {
        if (arr == null || idx < 0 || idx >= arr.length) return fallback;
        return arr[idx] != null ? arr[idx] : fallback;
    }

    public static <T> List<T> safeList(List<T> list) {
        return list != null ? list : Collections.emptyList();
    }

    // ─── NULL-SAFE FILE OPS ───────────────────────────────────────────────────

    public static List<String> readLines(Path file) {
        if (file == null || !Files.exists(file)) return Collections.emptyList();
        try { return Files.readAllLines(file); }
        catch (Exception e) { return Collections.emptyList(); }
    }

    public static String readString(Path file) {
        if (file == null || !Files.exists(file)) return "";
        try { return Files.readString(file); }
        catch (Exception e) { return ""; }
    }

    public static boolean createDirs(Path dir) {
        if (dir == null) return false;
        try { Files.createDirectories(dir); return true; }
        catch (Exception e) { return false; }
    }

    public static List<Path> listFiles(Path dir) {
        if (dir == null || !Files.exists(dir)) return Collections.emptyList();
        try { return Files.list(dir).toList(); }
        catch (Exception e) { return Collections.emptyList(); }
    }

    // ─── NULL-SAFE EXECUTION ─────────────────────────────────────────────────

    public static <T> T tryGet(Supplier<T> supplier, T fallback) {
        try { T result = supplier.get(); return result != null ? result : fallback; }
        catch (Exception e) { return fallback; }
    }

    public static void tryRun(Runnable r) {
        try { r.run(); } catch (Exception ignored) {}
    }

    // ─── SPLIT SAFE ───────────────────────────────────────────────────────────

    public static String[] splitSafe(String s, String regex, int minParts) {
        if (s == null) {
            String[] empty = new String[minParts];
            Arrays.fill(empty, "");
            return empty;
        }
        String[] parts = s.split(regex);
        if (parts.length >= minParts) return parts;
        String[] padded = Arrays.copyOf(parts, minParts);
        for (int i = parts.length; i < minParts; i++) padded[i] = "";
        return padded;
    }
}
