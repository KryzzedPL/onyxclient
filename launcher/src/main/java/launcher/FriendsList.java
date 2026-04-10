package launcher;

import java.nio.file.*;
import java.util.*;

public class FriendsList {

    private static final Path FILE = Paths.get(
        System.getProperty("user.home", "."), ".onyxclient", "friends.txt");

    public static List<String> load() {
        List<String> lines = SafeUtils.readLines(FILE);
        List<String> result = new ArrayList<>();
        for (String line : lines) {
            if (line != null && !line.isBlank()) result.add(line.trim());
        }
        return result;
    }

    public static void add(String name) {
        if (SafeUtils.isBlank(name)) return;
        List<String> list = load();
        if (!list.contains(name.trim())) {
            list.add(name.trim());
            save(list);
        }
    }

    public static void remove(String name) {
        if (SafeUtils.isBlank(name)) return;
        List<String> list = load();
        list.remove(name.trim());
        save(list);
    }

    private static void save(List<String> list) {
        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, list != null ? list : Collections.emptyList());
        } catch (Exception e) {
            System.err.println("[FriendsList] save: " + e.getMessage());
        }
    }
}
