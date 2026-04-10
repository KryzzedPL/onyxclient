package launcher;

/**
 * Entry point for the fat JAR.
 * This class does NOT extend Application - that's the trick.
 * JavaFX checks if the main class extends Application and blocks
 * fat JARs. By using a separate entry point, we bypass this check.
 */
public class Launcher {
    public static void main(String[] args) {
        Main.main(args);
    }
}
