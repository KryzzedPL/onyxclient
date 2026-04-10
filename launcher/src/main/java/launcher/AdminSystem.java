package launcher;

import java.net.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Admin system - detects owner by IP and grants admin permissions.
 */
public class AdminSystem {

    // Owner IP - hardcoded for security
    private static final Set<String> ADMIN_IPS = Set.of(
        "217.173.2.167"
    );

    private static Boolean isAdmin = null;
    private static String  currentIp = null;

    // Called once at startup - blocks max 3s
    public static void initSync() {
        if (isAdmin != null) return;
        try {
            var http = java.net.http.HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(3))
                .build();
            var req = java.net.http.HttpRequest.newBuilder(URI.create("https://api.ipify.org"))
                .GET().build();
            String ip = http.send(req, java.net.http.HttpResponse.BodyHandlers.ofString()).body();
            currentIp = ip != null ? ip.trim() : "";
            isAdmin = ADMIN_IPS.contains(currentIp);
            System.out.println("[OnyxClient] IP: " + currentIp + " | Admin: " + isAdmin);
        } catch (Exception e) {
            System.err.println("[AdminSystem] initSync failed: " + e.getMessage());
            isAdmin = false;
        }
    }

    /**
     * Checks async if current user is admin. Calls callback with result.
     */
    public static CompletableFuture<Boolean> checkAdmin() {
        return CompletableFuture.supplyAsync(() -> {
            if (isAdmin != null) return isAdmin;
            try {
                var http = java.net.http.HttpClient.newBuilder()
                    .connectTimeout(java.time.Duration.ofSeconds(5))
                    .build();
                var req = java.net.http.HttpRequest.newBuilder(URI.create("https://api.ipify.org"))
                    .GET().build();
                String ip = http.send(req, java.net.http.HttpResponse.BodyHandlers.ofString()).body();
                currentIp = ip != null ? ip.trim() : "";
                isAdmin = ADMIN_IPS.contains(currentIp);
                System.out.println("[OnyxClient] IP: " + currentIp + " | Admin: " + isAdmin);
            } catch (Exception e) {
                System.err.println("[AdminSystem] IP check failed: " + e.getMessage());
                isAdmin = false;
            }
            return isAdmin;
        });
    }

    public static boolean isAdmin() {
        return Boolean.TRUE.equals(isAdmin);
    }

    public static String getCurrentIp() {
        return SafeUtils.safe(currentIp, "unknown");
    }
}
