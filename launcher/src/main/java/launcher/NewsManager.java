package launcher;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class NewsManager {

    private static final Path FILE = Paths.get(
        System.getProperty("user.home", "."), ".onyxclient", "news.txt");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    // Format: DATE|ICON|TITLE|BODY
    public static List<String[]> loadNews() {
        List<String[]> result = new ArrayList<>();
        List<String> lines = SafeUtils.readLines(FILE);
        // Reverse so newest first
        for (int i = lines.size() - 1; i >= 0; i--) {
            String line = lines.get(i);
            if (line == null || line.isBlank()) continue;
            String[] parts = SafeUtils.splitSafe(line, "\\|", 4);
            result.add(parts);
        }
        // If no custom news, return defaults
        if (result.isEmpty()) {
            result.add(new String[]{"09.04.2026", "🚀", "OnyxClient v1.0.0 — Premiera!", "Witamy w OnyxClient! Launcher obsługuje wersje 1.8.9 - 1.21.11, mody FPS i logowanie Microsoft."});
            result.add(new String[]{"08.04.2026", "🧩", "Nowe mody FPS — Sodium 0.6", "Zaktualizowaliśmy paczki modów. Sodium 0.6 przynosi do 40% więcej FPS na 1.21.x."});
            result.add(new String[]{"07.04.2026", "⚔", "Wsparcie dla 1.21.11", "Najnowsza wersja Minecraft jest już dostępna z pełnym zestawem modów PVP."});
        }
        return result;
    }

    public static boolean addNews(String icon, String title, String body) {
        if (SafeUtils.isBlank(title) || SafeUtils.isBlank(body)) return false;
        try {
            Files.createDirectories(FILE.getParent());
            String date = LocalDate.now().format(FMT);
            String line = date + "|" + SafeUtils.safe(icon, "📢") + "|" + title.trim() + "|" + body.trim() + "\n";
            Files.writeString(FILE, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return true;
        } catch (Exception e) {
            System.err.println("[NewsManager] addNews: " + e.getMessage());
            return false;
        }
    }

    public static boolean deleteNews(String title) {
        if (SafeUtils.isBlank(title)) return false;
        try {
            List<String> lines = SafeUtils.readLines(FILE);
            List<String> newLines = new ArrayList<>();
            boolean removed = false;
            for (String line : lines) {
                if (line != null && !line.isBlank()) {
                    String[] parts = SafeUtils.splitSafe(line, "\\|", 4);
                    if (parts[2].trim().equalsIgnoreCase(title.trim())) {
                        removed = true;
                    } else {
                        newLines.add(line);
                    }
                }
            }
            if (removed) Files.write(FILE, newLines);
            return removed;
        } catch (Exception e) {
            System.err.println("[NewsManager] deleteNews: " + e.getMessage());
            return false;
        }
    }
}
