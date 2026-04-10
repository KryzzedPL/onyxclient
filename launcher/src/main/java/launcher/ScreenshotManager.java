package launcher;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

public class ScreenshotManager {

    private static final Path SCREENSHOTS_DIR = Paths.get(
        System.getProperty("user.home", "."), ".onyxclient", "minecraft", "screenshots");

    public static List<Path> getScreenshots() {
        if (!Files.exists(SCREENSHOTS_DIR)) return Collections.emptyList();
        try {
            return Files.list(SCREENSHOTS_DIR)
                .filter(p -> p != null && (p.toString().endsWith(".png") || p.toString().endsWith(".jpg")))
                .sorted(Comparator.reverseOrder())
                .collect(Collectors.toList());
        } catch (Exception e) {
            System.err.println("[Screenshots] list: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    public static void openFolder() {
        try {
            Files.createDirectories(SCREENSHOTS_DIR);
            java.awt.Desktop.getDesktop().open(SCREENSHOTS_DIR.toFile());
        } catch (Exception e) {
            System.err.println("[Screenshots] openFolder: " + e.getMessage());
        }
    }

    public static void delete(Path screenshot) {
        if (screenshot == null) return;
        try { Files.deleteIfExists(screenshot); }
        catch (Exception e) { System.err.println("[Screenshots] delete: " + e.getMessage()); }
    }
}
