package launcher;

import javafx.scene.image.*;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;

public class SkinFetcher {

    private static final Path CACHE_DIR = Paths.get(
        System.getProperty("user.home", "."), ".onyxclient", "skins");

    private static final HttpClient HTTP;
    static {
        HttpClient client = null;
        try {
            client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .connectTimeout(java.time.Duration.ofSeconds(8))
                .build();
        } catch (Exception ignored) {}
        HTTP = client;
    }

    public static Image getHead(String username, boolean premium) {
        if (SafeUtils.isBlank(username)) return generateAvatar("?", 32);
        try {
            Files.createDirectories(CACHE_DIR);
            Path cached = CACHE_DIR.resolve(username.replaceAll("[^a-zA-Z0-9_]", "_") + "_head.png");

            // Use cached if less than 1 hour old
            if (Files.exists(cached) && Files.size(cached) > 100 &&
                System.currentTimeMillis() - Files.getLastModifiedTime(cached).toMillis() < 3_600_000) {
                return new Image(cached.toUri().toString(), 32, 32, true, true);
            }

            if (premium && HTTP != null) {
                try {
                    String url = "https://crafatar.com/avatars/" + username + "?size=32&overlay";
                    HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                        .header("User-Agent", "OnyxClient/1.0").GET().build();
                    HttpResponse<byte[]> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofByteArray());
                    if (resp != null && resp.statusCode() == 200 && resp.body() != null && resp.body().length > 100) {
                        Files.write(cached, resp.body());
                        return new Image(new ByteArrayInputStream(resp.body()), 32, 32, true, true);
                    }
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}

        return generateAvatar(username, 32);
    }

    private static Image generateAvatar(String username, int size) {
        try {
            String u = SafeUtils.safe(username, "?");
            int hash = Math.abs(u.hashCode());
            int r = 80  + (hash % 100);
            int g = 40  + ((hash / 100) % 80);
            int b = 120 + ((hash / 10000) % 100);

            BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new java.awt.Color(r, g, b));
            g2.fillOval(0, 0, size, size);
            g2.setColor(java.awt.Color.WHITE);
            g2.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, (int)(size * 0.5)));
            java.awt.FontMetrics fm = g2.getFontMetrics();
            String letter = u.substring(0, 1).toUpperCase();
            g2.drawString(letter, (size - fm.stringWidth(letter)) / 2, (size - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(img, "PNG", baos);
            return new Image(new ByteArrayInputStream(baos.toByteArray()), size, size, true, true);
        } catch (Exception e) {
            return null;
        }
    }
}
