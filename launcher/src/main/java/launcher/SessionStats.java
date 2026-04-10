package launcher;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class SessionStats {

    private static final Path BASE_DIR    = Paths.get(System.getProperty("user.home", "."), ".onyxclient");
    private static final Path STATS_FILE  = BASE_DIR.resolve("stats.properties");
    private static final Path HISTORY_FILE = BASE_DIR.resolve("history.txt");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public static void resetStats() {
        try { Files.deleteIfExists(STATS_FILE); Files.deleteIfExists(HISTORY_FILE); }
        catch (Exception e) { System.err.println("[Stats] reset: " + e.getMessage()); }
    }

    public static void recordSession(String version, long durationMinutes) {
        if (SafeUtils.isBlank(version) || durationMinutes < 0) return;
        try {
            Files.createDirectories(BASE_DIR);
            Properties props = loadProps();
            long prev  = parseLong(props.getProperty("time_" + version, "0"));
            long total = parseLong(props.getProperty("time_total", "0"));
            props.setProperty("time_" + version, String.valueOf(prev + durationMinutes));
            props.setProperty("time_total",       String.valueOf(total + durationMinutes));
            saveProps(props);
            String entry = LocalDateTime.now().format(FMT) + " | " + version + " | " + durationMinutes + " min\n";
            Files.writeString(HISTORY_FILE, entry, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception e) {
            System.err.println("[Stats] recordSession: " + e.getMessage());
        }
    }

    public static long getPlaytimeMinutes(String version) {
        if (SafeUtils.isBlank(version)) return 0;
        return parseLong(SafeUtils.tryGet(() -> loadProps().getProperty("time_" + version, "0"), "0"));
    }

    public static long getTotalPlaytimeMinutes() {
        return parseLong(SafeUtils.tryGet(() -> loadProps().getProperty("time_total", "0"), "0"));
    }

    public static String formatTime(long minutes) {
        if (minutes <= 0) return "0 min";
        if (minutes < 60) return minutes + " min";
        return (minutes / 60) + "h " + (minutes % 60) + "min";
    }

    public static List<String> getHistory(int limit) {
        List<String> lines = SafeUtils.readLines(HISTORY_FILE);
        List<String> result = new ArrayList<>();
        int from = Math.max(0, lines.size() - limit);
        for (int i = lines.size() - 1; i >= from; i--) {
            String line = lines.get(i);
            if (line != null && !line.isBlank()) result.add(line);
        }
        return result;
    }

    public static void saveProfile(String name, boolean premium, String version) {
        if (SafeUtils.isBlank(name)) return;
        try {
            Files.createDirectories(BASE_DIR);
            Properties props = loadProps();
            String profiles = SafeUtils.safe(props.getProperty("profiles"), "");
            if (!profiles.contains(name)) {
                profiles = profiles.isEmpty() ? name : profiles + "," + name;
                props.setProperty("profiles", profiles);
            }
            props.setProperty("profile_" + name + "_premium", String.valueOf(premium));
            props.setProperty("profile_" + name + "_version", SafeUtils.safe(version, "1.8.9"));
            saveProps(props);
        } catch (Exception e) {
            System.err.println("[Stats] saveProfile: " + e.getMessage());
        }
    }

    public static List<String[]> getProfiles() {
        List<String[]> result = new ArrayList<>();
        try {
            Properties props = loadProps();
            String profiles = SafeUtils.safe(props.getProperty("profiles"), "");
            if (profiles.isBlank()) return result;
            for (String name : profiles.split(",")) {
                if (SafeUtils.isBlank(name)) continue;
                result.add(new String[]{
                    name,
                    SafeUtils.safe(props.getProperty("profile_" + name + "_premium"), "false"),
                    SafeUtils.safe(props.getProperty("profile_" + name + "_version"), "1.8.9")
                });
            }
        } catch (Exception e) {
            System.err.println("[Stats] getProfiles: " + e.getMessage());
        }
        return result;
    }

    public static void deleteProfile(String name) {
        if (SafeUtils.isBlank(name)) return;
        try {
            Properties props = loadProps();
            String profiles = SafeUtils.safe(props.getProperty("profiles"), "");
            List<String> list = new ArrayList<>(Arrays.asList(profiles.split(",")));
            list.remove(name);
            props.setProperty("profiles", String.join(",", list));
            props.remove("profile_" + name + "_premium");
            props.remove("profile_" + name + "_version");
            saveProps(props);
        } catch (Exception e) {
            System.err.println("[Stats] deleteProfile: " + e.getMessage());
        }
    }

    private static Properties loadProps() {
        Properties props = new Properties();
        if (!Files.exists(STATS_FILE)) return props;
        try (InputStream in = Files.newInputStream(STATS_FILE)) { props.load(in); }
        catch (Exception ignored) {}
        return props;
    }

    private static void saveProps(Properties props) throws IOException {
        Files.createDirectories(BASE_DIR);
        try (OutputStream out = Files.newOutputStream(STATS_FILE)) {
            props.store(out, "OnyxClient Stats");
        }
    }

    private static long parseLong(String s) {
        try { return Long.parseLong(SafeUtils.safe(s, "0").trim()); }
        catch (Exception e) { return 0; }
    }
}
