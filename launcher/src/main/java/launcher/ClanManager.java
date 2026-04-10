package launcher;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class ClanManager {

    private static final Path FILE = Paths.get(
        System.getProperty("user.home", "."), ".onyxclient", "clans.txt");

    // Format: TAG|NAME|MEMBERS|OWNER
    public static List<String[]> loadClans() {
        List<String[]> result = new ArrayList<>();
        for (String line : SafeUtils.readLines(FILE)) {
            if (line == null || line.isBlank()) continue;
            String[] parts = SafeUtils.splitSafe(line, "\\|", 4);
            result.add(parts);
        }
        return result;
    }

    public static boolean createClan(String tag, String name, String owner) {
        if (SafeUtils.isBlank(tag) || SafeUtils.isBlank(name)) return false;
        tag = tag.trim().toUpperCase();
        if (tag.length() > 5) tag = tag.substring(0, 5);

        // Check if tag already exists
        for (String[] c : loadClans()) {
            if (c[0].equalsIgnoreCase(tag)) return false; // tag taken
        }

        try {
            Files.createDirectories(FILE.getParent());
            String line = tag + "|" + name.trim() + "|1|" + SafeUtils.safe(owner, "Unknown") + "\n";
            Files.writeString(FILE, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return true;
        } catch (Exception e) {
            System.err.println("[ClanManager] createClan: " + e.getMessage());
            return false;
        }
    }

    public static boolean deleteClan(String tag) {
        if (SafeUtils.isBlank(tag)) return false;
        try {
            List<String> lines = SafeUtils.readLines(FILE);
            List<String> newLines = new ArrayList<>();
            boolean removed = false;
            for (String line : lines) {
                if (line != null && !line.isBlank() && !line.startsWith(tag.toUpperCase() + "|")) {
                    newLines.add(line);
                } else {
                    removed = true;
                }
            }
            Files.write(FILE, newLines);
            return removed;
        } catch (Exception e) {
            System.err.println("[ClanManager] deleteClan: " + e.getMessage());
            return false;
        }
    }

    public static boolean joinClan(String tag, String username) {
        if (SafeUtils.isBlank(tag) || SafeUtils.isBlank(username)) return false;
        try {
            List<String> lines = SafeUtils.readLines(FILE);
            List<String> newLines = new ArrayList<>();
            boolean found = false;
            for (String line : lines) {
                if (line != null && line.startsWith(tag.toUpperCase() + "|")) {
                    String[] parts = SafeUtils.splitSafe(line.trim(), "\\|", 4);
                    int members = 1;
                    try { members = Integer.parseInt(parts[2]); } catch (Exception ignored) {}
                    newLines.add(parts[0] + "|" + parts[1] + "|" + (members + 1) + "|" + parts[3]);
                    found = true;
                } else if (line != null && !line.isBlank()) {
                    newLines.add(line);
                }
            }
            if (found) Files.write(FILE, newLines);
            return found;
        } catch (Exception e) {
            System.err.println("[ClanManager] joinClan: " + e.getMessage());
            return false;
        }
    }
}
