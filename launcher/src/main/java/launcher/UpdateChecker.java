package launcher;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;

/**
 * Sprawdza dostępność aktualizacji OnyxClient
 * Pobiera informacje z GitHub Releases lub własnego serwera
 */
public class UpdateChecker {

    // URL do pliku z informacją o najnowszej wersji
    // Możesz to hostować na GitHub Pages, własnym serwerze, lub GitHub Releases
    // ZMIEŃ "TWOJ_USERNAME" na swój username GitHub!
    private static final String VERSION_CHECK_URL = "https://KryzzedPL.github.io/onyxclient/version.json";
    
    // Aktualna wersja clienta
    public static final String CURRENT_VERSION = "1.0.1";
    
    private static UpdateInfo cachedUpdate = null;
    private static long lastCheck = 0;
    private static final long CHECK_INTERVAL = 3600_000; // 1 godzina

    public static class UpdateInfo {
        public String version;
        public String downloadUrl;
        public String changelog;
        public boolean isNewer;
        
        public UpdateInfo(String version, String downloadUrl, String changelog, boolean isNewer) {
            this.version = version;
            this.downloadUrl = downloadUrl;
            this.changelog = changelog;
            this.isNewer = isNewer;
        }
    }

    /**
     * Sprawdza czy dostępna jest nowa wersja
     * @return UpdateInfo lub null jeśli nie ma aktualizacji lub błąd
     */
    public static UpdateInfo checkForUpdates() {
        long now = System.currentTimeMillis();
        
        // Cache - sprawdzaj max raz na godzinę
        if (cachedUpdate != null && (now - lastCheck) < CHECK_INTERVAL) {
            return cachedUpdate;
        }
        
        try {
            HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .build();
            
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(VERSION_CHECK_URL))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
            
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                String json = response.body();
                UpdateInfo info = parseVersionJson(json);
                
                lastCheck = now;
                cachedUpdate = info;
                return info;
            }
        } catch (Exception e) {
            System.err.println("[UpdateChecker] Błąd sprawdzania aktualizacji: " + e.getMessage());
        }
        
        return null;
    }

    /**
     * Parsuje JSON z informacją o wersji
     * Format: {"version":"1.0.2","downloadUrl":"https://...","changelog":"- Naprawiono..."}
     */
    private static UpdateInfo parseVersionJson(String json) {
        try {
            // Prosty parser JSON (bez bibliotek)
            String version = extractJsonValue(json, "version");
            String downloadUrl = extractJsonValue(json, "downloadUrl");
            String changelog = extractJsonValue(json, "changelog");
            
            boolean isNewer = compareVersions(version, CURRENT_VERSION) > 0;
            
            return new UpdateInfo(version, downloadUrl, changelog, isNewer);
        } catch (Exception e) {
            System.err.println("[UpdateChecker] Błąd parsowania JSON: " + e.getMessage());
            return null;
        }
    }

    /**
     * Pobiera wartość z prostego JSON
     */
    private static String extractJsonValue(String json, String key) {
        String search = "\"" + key + "\"";
        int start = json.indexOf(search);
        if (start == -1) return "";
        
        start = json.indexOf("\"", start + search.length());
        if (start == -1) return "";
        start++; // Pomiń cudzysłów
        
        int end = json.indexOf("\"", start);
        if (end == -1) return "";
        
        return json.substring(start, end)
            .replace("\\n", "\n")
            .replace("\\\"", "\"");
    }

    /**
     * Porównuje wersje (format: X.Y.Z)
     * @return >0 jeśli v1 > v2, 0 jeśli równe, <0 jeśli v1 < v2
     */
    private static int compareVersions(String v1, String v2) {
        String[] parts1 = v1.split("\\.");
        String[] parts2 = v2.split("\\.");
        
        int maxLen = Math.max(parts1.length, parts2.length);
        
        for (int i = 0; i < maxLen; i++) {
            int num1 = i < parts1.length ? parseVersionPart(parts1[i]) : 0;
            int num2 = i < parts2.length ? parseVersionPart(parts2[i]) : 0;
            
            if (num1 != num2) {
                return num1 - num2;
            }
        }
        
        return 0;
    }

    private static int parseVersionPart(String part) {
        try {
            return Integer.parseInt(part.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Pobiera i instaluje aktualizację
     * @param downloadUrl URL do pobrania nowej wersji
     * @param progressCallback callback do aktualizacji paska postępu (0.0 - 1.0)
     * @return true jeśli sukces
     */
    public static boolean downloadAndInstall(String downloadUrl, ProgressCallback progressCallback) {
        try {
            // Ścieżki
            Path tempFile = Files.createTempFile("onyxclient-update-", ".jar");
            Path currentJar = getCurrentJarPath();
            Path backupJar = currentJar.resolveSibling(currentJar.getFileName() + ".backup");
            
            // Pobierz nową wersję
            if (progressCallback != null) progressCallback.onProgress(0.0, "Pobieranie aktualizacji...");
            
            HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .build();
            
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(downloadUrl))
                .GET()
                .build();
            
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            
            if (response.statusCode() != 200) {
                throw new IOException("HTTP " + response.statusCode());
            }
            
            long totalSize = response.headers().firstValueAsLong("content-length").orElse(-1);
            long downloaded = 0;
            
            try (InputStream in = response.body();
                 OutputStream out = Files.newOutputStream(tempFile)) {
                
                byte[] buffer = new byte[8192];
                int read;
                
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    downloaded += read;
                    
                    if (progressCallback != null && totalSize > 0) {
                        double progress = (double) downloaded / totalSize;
                        progressCallback.onProgress(progress * 0.8, "Pobieranie: " + (downloaded / 1024 / 1024) + " MB");
                    }
                }
            }
            
            if (progressCallback != null) progressCallback.onProgress(0.85, "Tworzenie kopii zapasowej...");
            
            // Backup starej wersji
            if (Files.exists(currentJar)) {
                Files.copy(currentJar, backupJar, StandardCopyOption.REPLACE_EXISTING);
            }
            
            if (progressCallback != null) progressCallback.onProgress(0.9, "Instalowanie aktualizacji...");
            
            // Zastąp starą wersję nową
            Files.move(tempFile, currentJar, StandardCopyOption.REPLACE_EXISTING);
            
            if (progressCallback != null) progressCallback.onProgress(1.0, "Aktualizacja zakończona!");
            
            // Usuń backup po pomyślnej instalacji (opcjonalnie)
            // Files.deleteIfExists(backupJar);
            
            return true;
            
        } catch (Exception e) {
            System.err.println("[UpdateChecker] Błąd instalacji aktualizacji: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Znajduje ścieżkę do aktualnego JAR launchera
     */
    private static Path getCurrentJarPath() {
        try {
            // Próbuj znaleźć JAR z którego uruchomiono launcher
            String jarPath = UpdateChecker.class.getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI()
                .getPath();
            
            Path path = Paths.get(jarPath);
            
            // Jeśli to JAR, zwróć jego ścieżkę
            if (Files.isRegularFile(path) && path.toString().endsWith(".jar")) {
                return path;
            }
            
            // Fallback - szukaj w katalogu instalacji
            Path installDir = Paths.get(System.getProperty("user.home"), ".onyxclient");
            Path launcherJar = installDir.resolve("OnyxClient.jar");
            
            if (Files.exists(launcherJar)) {
                return launcherJar;
            }
            
            // Ostatni fallback
            return Paths.get("OnyxClient.jar");
            
        } catch (Exception e) {
            System.err.println("[UpdateChecker] Nie można znaleźć ścieżki JAR: " + e.getMessage());
            return Paths.get("OnyxClient.jar");
        }
    }

    /**
     * Callback do raportowania postępu pobierania
     */
    public interface ProgressCallback {
        void onProgress(double progress, String status);
    }

    /**
     * Wymusza sprawdzenie aktualizacji (ignoruje cache)
     */
    public static UpdateInfo forceCheck() {
        cachedUpdate = null;
        lastCheck = 0;
        return checkForUpdates();
    }
}
