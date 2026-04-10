package launcher;

import java.net.*;
import java.util.concurrent.CompletableFuture;

public class ServerChecker {

    public static CompletableFuture<int[]> check(String host, int port) {
        return CompletableFuture.supplyAsync(() -> {
            long start = System.currentTimeMillis();
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(host, port), 3000);
                int ping = (int)(System.currentTimeMillis() - start);
                return new int[]{1, ping}; // online, ping
            } catch (Exception e) {
                return new int[]{0, -1}; // offline
            }
        });
    }
}
