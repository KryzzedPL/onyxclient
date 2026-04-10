package launcher;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.paint.Color;

import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.AlphaComposite;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.LongConsumer;
import java.util.concurrent.Executors;
import java.util.zip.*;
import javax.imageio.ImageIO;

public class GameLauncher {

    private static final String MANIFEST_URL = "https://launchermeta.mojang.com/mc/game/version_manifest_v2.json";
    private static final Path   BASE_DIR     = Paths.get(System.getProperty("user.home"), ".onyxclient");
    private static final Path   MC_DIR       = BASE_DIR.resolve("minecraft");
    private static final int    MAX_RETRIES  = 3;

    private static final String OS_NAME;
    private static final String OS_ARCH_FULL;
    static {
        String os   = System.getProperty("os.name",  "").toLowerCase();
        String arch = System.getProperty("os.arch",  "").toLowerCase();
        OS_NAME      = os.contains("win") ? "windows" : os.contains("mac") ? "macos" : "linux";
        String a     = (arch.contains("amd64") || arch.contains("x86_64")) ? "x64"
                     : arch.contains("aarch64") ? "arm64" : "x86";
        OS_ARCH_FULL = OS_NAME + "-" + a;
    }

    // ─── PUBLIC ENTRY POINT ───────────────────────────────────────────────────

    public static void launch(String version, int ramGb, String username, boolean premium,
                               ProgressBar progressBar, Label statusLabel, Button playBtn) {
        launch(version, ramGb, username, premium, progressBar, statusLabel, playBtn, null);
    }

    public static void launch(String version, int ramGb, String username, boolean premium,
                               ProgressBar progressBar, Label statusLabel, Button playBtn,
                               LongConsumer onLaunched) {
        playBtn.setDisable(true);
        progressBar.setVisible(true);
        progressBar.setProgress(0);

        Executors.newSingleThreadExecutor().submit(() -> {
            try {
                HttpClient http = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.ALWAYS)
                    .connectTimeout(java.time.Duration.ofSeconds(15))
                    .build();

                setStatus(statusLabel, "📋  Pobieranie manifestu...", "#a78bfa");
                setProgress(progressBar, 0.03);
                String manifest = getWithRetry(http, MANIFEST_URL);
                String verUrl   = findVersionUrl(manifest, version);
                if (verUrl == null) { fail(statusLabel, playBtn, progressBar, "❌  Wersja " + version + " nie znaleziona!"); return; }

                setStatus(statusLabel, "📋  Pobieranie danych wersji...", "#a78bfa");
                setProgress(progressBar, 0.07);
                Path versionDir  = MC_DIR.resolve("versions").resolve(version);
                Files.createDirectories(versionDir);
                Path versionJsonFile = versionDir.resolve(version + ".json");
                if (!Files.exists(versionJsonFile))
                    Files.writeString(versionJsonFile, getWithRetry(http, verUrl));
                String json = Files.readString(versionJsonFile);

                Path clientJar  = versionDir.resolve(version + ".jar");
                String clientUrl  = extractClientUrl(json);
                String clientSha1 = extractClientSha1(json);
                if (clientUrl == null) { fail(statusLabel, playBtn, progressBar, "❌  Brak URL client.jar!"); return; }

                if (!fileValid(clientJar, clientSha1, 100_000)) {
                    setStatus(statusLabel, "📥  Pobieranie Minecraft " + version + "...", "#a78bfa");
                    downloadWithRetry(http, clientUrl, clientJar, progressBar, 0.07, 0.45);
                    if (!fileValid(clientJar, clientSha1, 100_000)) { fail(statusLabel, playBtn, progressBar, "❌  client.jar uszkodzony!"); return; }
                } else { setProgress(progressBar, 0.45); }

                // Patch JAR with ONYX icon
                patchClientJar(clientJar);

                // ── Step 3.5: Install Fabric + OnyxClient mod ─────────────────
                setStatus(statusLabel, "🧵  Instalowanie Fabric + OnyxClient mod...", "#a78bfa");

                // CRITICAL: Remove 0.19.x before anything else
                FabricInstaller.forceRemoveUnstableFabric();

                String fabricVersionId = null;
                try {
                    // Check if stable Fabric already installed - skip re-download
                    String existingFabric = FabricInstaller.getInstalledStableFabricVersion(version);
                    if (existingFabric != null) {
                        System.out.println("[OnyxClient] Fabric already installed: " + existingFabric);
                        fabricVersionId = existingFabric;
                        // Still install mod if needed
                        FabricInstaller.installModOnly(version, progressBar, statusLabel);
                    } else {
                        fabricVersionId = FabricInstaller.setup(version, progressBar, statusLabel);
                    }
                } catch (Exception e) {
                    System.err.println("[OnyxClient] Fabric setup failed: " + e.getMessage() + " — launching vanilla");
                }

                setStatus(statusLabel, "📦  Pobieranie bibliotek...", "#a78bfa");
                Path libsDir    = MC_DIR.resolve("libraries");
                Path nativesDir = versionDir.resolve("natives");
                Files.createDirectories(libsDir);
                Files.createDirectories(nativesDir);
                List<Path> classpath = new ArrayList<>();
                classpath.add(clientJar);
                downloadLibraries(http, json, libsDir, nativesDir, classpath, progressBar);

                setStatus(statusLabel, "🔧  Weryfikacja natywnych bibliotek...", "#a78bfa");
                setProgress(progressBar, 0.82);
                ensureNatives(http, json, libsDir, nativesDir);

                String criticalLib = OS_NAME.equals("windows") ? "lwjgl.dll" : "liblwjgl.so";
                if (!Files.exists(nativesDir.resolve(criticalLib))) {
                    setStatus(statusLabel, "⚠  Wymuszam ekstrakcję natywnych...", "#f59e0b");
                    forceExtractAllNatives(libsDir, nativesDir);
                }
                if (!Files.exists(nativesDir.resolve(criticalLib))) { fail(statusLabel, playBtn, progressBar, "❌  Brak " + criticalLib + "!"); return; }

                setStatus(statusLabel, "🎨  Pobieranie zasobów (może chwilę potrwać)...", "#a78bfa");
                Path assetsDir = MC_DIR.resolve("assets");
                String assetIndex = downloadAssets(http, json, assetsDir);
                setProgress(progressBar, 0.95);

                String mainClass = extractMainClass(json);
                if (mainClass == null || mainClass.isBlank()) mainClass = "net.minecraft.client.main.Main";

                // Use Fabric main class if installed
                if (fabricVersionId != null) {
                    mainClass = FabricInstaller.getFabricMainClass();
                    classpath = mergeClasspathPreferFabric(classpath, FabricInstaller.getFabricClasspath(fabricVersionId));
                }

                setStatus(statusLabel, "🚀  Uruchamianie Minecraft " + version + "...", "#4ade80");
                setProgress(progressBar, 1.0);

                Process proc = launchGame(version, ramGb, username, classpath, nativesDir, assetsDir, assetIndex, mainClass);
                Thread.sleep(3000);
                if (!proc.isAlive()) {
                    int code = proc.exitValue();
                    fail(statusLabel, playBtn, progressBar, "❌  Minecraft zakończył się (kod " + code + "). Sprawdź ~/.onyxclient/minecraft.log");
                    return;
                }

                Platform.runLater(() -> {
                    progressBar.setVisible(false);
                    progressBar.setProgress(0);
                    playBtn.setDisable(false);
                    setStatus(statusLabel, "✅  Minecraft " + version + " uruchomiony! (PID " + proc.pid() + ")", "#4ade80");
                });
                if (onLaunched != null) onLaunched.accept(proc.pid());

            } catch (Exception ex) {
                ex.printStackTrace();
                fail(statusLabel, playBtn, progressBar, "❌  " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            }
        });
    }

    // ─── PATCH CLIENT JAR ─────────────────────────────────────────────────────

    private static void patchClientJar(Path clientJar) {
        Path flag = clientJar.resolveSibling(clientJar.getFileName() + ".patched");
        if (Files.exists(flag)) return;
        try {
            System.out.println("[OnyxClient] Patching client.jar icons...");
            BufferedImage icon16 = generateIconImage(16);
            BufferedImage icon32 = generateIconImage(32);
            Path tmp = clientJar.resolveSibling("client_tmp.jar");
            try (ZipInputStream zin  = new ZipInputStream(Files.newInputStream(clientJar));
                 ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(tmp))) {
                ZipEntry entry;
                while ((entry = zin.getNextEntry()) != null) {
                    String name = entry.getName();
                    if (name.equals("icons/icon_16x16.png")) {
                        zout.putNextEntry(new ZipEntry(name));
                        ImageIO.write(icon16, "PNG", zout);
                    } else if (name.equals("icons/icon_32x32.png")) {
                        zout.putNextEntry(new ZipEntry(name));
                        ImageIO.write(icon32, "PNG", zout);
                    } else {
                        zout.putNextEntry(new ZipEntry(name));
                        zin.transferTo(zout);
                    }
                    zout.closeEntry();
                    zin.closeEntry();
                }
            }
            Files.move(tmp, clientJar, StandardCopyOption.REPLACE_EXISTING);
            Files.createFile(flag);
            System.out.println("[OnyxClient] Patched OK.");
        } catch (Exception e) {
            System.err.println("[WARN] Patch failed: " + e.getMessage());
        }
    }

    private static BufferedImage generateIconImage(int size) throws Exception {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new java.awt.Color(0x0d0d2b));
        g.fillRoundRect(0, 0, size, size, size / 3, size / 3);
        GradientPaint border = new GradientPaint(0, 0, new java.awt.Color(0x7c3aed), size, size, new java.awt.Color(0x4f46e5));
        g.setPaint(border);
        g.setStroke(new BasicStroke(Math.max(1f, size / 12f)));
        g.drawRoundRect(1, 1, size - 2, size - 2, size / 3, size / 3);
        int fontSize = (int)(size * 0.58);
        Font font = new Font("Arial", Font.BOLD, fontSize);
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        String letter = "O";
        int tx = (size - fm.stringWidth(letter)) / 2;
        int ty = (size - fm.getHeight()) / 2 + fm.getAscent();
        GlyphVector gv = font.createGlyphVector(g.getFontRenderContext(), letter);
        java.awt.Shape shape = gv.getOutline(tx, ty);
        GradientPaint textGrad = new GradientPaint(tx, ty - fontSize, java.awt.Color.WHITE, tx, ty, new java.awt.Color(0xa78bfa));
        g.setPaint(textGrad);
        g.fill(shape);
        g.dispose();
        return img;
    }

    // ─── LAUNCH PROCESS ───────────────────────────────────────────────────────

    private static String findJavaExe() {
        // 1. Check if current process is java.exe (not OnyxClient.exe)
        String currentExe = ProcessHandle.current().info().command().orElse("");
        String exeName = Paths.get(currentExe).getFileName().toString().toLowerCase();
        if (exeName.equals("java.exe") || exeName.equals("java")) {
            return currentExe;
        }

        // 2. Look for java in java.home/bin (jpackage sets this to runtime folder)
        Path javaHome = Paths.get(System.getProperty("java.home", ""));
        Path javaExe = javaHome.resolve("bin").resolve(OS_NAME.equals("windows") ? "java.exe" : "java");
        if (Files.exists(javaExe)) return javaExe.toString();

        // 3. Look for java next to the launcher exe (jpackage runtime folder)
        try {
            Path launcherDir = Paths.get(currentExe).getParent();
            if (launcherDir != null) {
                // jpackage structure: launcher.exe is in root, runtime is in runtime/
                Path runtimeJava = launcherDir.resolve("runtime").resolve("bin")
                    .resolve(OS_NAME.equals("windows") ? "java.exe" : "java");
                if (Files.exists(runtimeJava)) return runtimeJava.toString();
            }
        } catch (Exception ignored) {}

        // 4. Fallback - hope java is on PATH
        return OS_NAME.equals("windows") ? "java.exe" : "java";
    }

    private static Process launchGame(String version, int ramGb, String username,
            List<Path> classpath, Path nativesDir, Path assetsDir,
            String assetIndex, String mainClass) throws Exception {
        String javaExe = findJavaExe();
        System.out.println("[OnyxClient] Using Java: " + javaExe);

        String cp = String.join(File.pathSeparator,
            classpath.stream().map(p -> p.toAbsolutePath().toString()).toList());

        List<String> cmd = new ArrayList<>(List.of(
            javaExe,
            "-Xmx" + ramGb + "G", "-Xms512M",
            "-XX:+UseG1GC", "-XX:+ParallelRefProcEnabled",
            "-XX:MaxGCPauseMillis=200", "-XX:+UnlockExperimentalVMOptions",
            "-XX:+DisableExplicitGC", "-XX:G1NewSizePercent=20",
            "-XX:G1ReservePercent=20", "-XX:G1HeapRegionSize=32M",
            "--enable-native-access=ALL-UNNAMED",
            "-Djava.library.path=" + nativesDir.toAbsolutePath(),
            "-Dorg.lwjgl.librarypath=" + nativesDir.toAbsolutePath(),
            "-Dminecraft.launcher.brand=OnyxClient",
            "-Dminecraft.launcher.version=1.0.0",
            "-Dfabric.gameVersion=" + version,
            "-cp", cp, mainClass,
            "--username", username, "--version", version,
            "--gameDir", MC_DIR.toAbsolutePath().toString(),
            "--assetsDir", assetsDir.toAbsolutePath().toString(),
            "--assetIndex", assetIndex != null ? assetIndex : version,
            "--accessToken", "0", "--userType", "legacy", "--versionType", "release"
        ));

        Files.createDirectories(MC_DIR);
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(MC_DIR.toFile());
        pb.redirectErrorStream(true);
        pb.redirectOutput(BASE_DIR.resolve("minecraft.log").toFile());
        System.out.println("[OnyxClient] PID launching, OS/Arch: " + OS_ARCH_FULL);
        return pb.start();
    }

    // ─── LIBRARIES ────────────────────────────────────────────────────────────

    private static void downloadLibraries(HttpClient http, String json,
            Path libsDir, Path nativesDir, List<Path> classpath, ProgressBar bar) throws Exception {
        int libStart = json.indexOf("\"libraries\"");
        if (libStart == -1) return;
        int arrStart = json.indexOf("[", libStart);
        int arrEnd   = findBracket(json, arrStart, '[', ']');
        List<String> libs = splitObjects(json.substring(arrStart + 1, arrEnd));
        int total = libs.size(), done = 0;
        for (String lib : libs) {
            done++;
            setProgress(bar, 0.45 + 0.35 * ((double) done / total));
            if (!passesRules(lib)) continue;
            String aUrl  = nestedVal(lib, "\"artifact\"", "\"url\"");
            String aPath = nestedVal(lib, "\"artifact\"", "\"path\"");
            String aSha  = nestedVal(lib, "\"artifact\"", "\"sha1\"");
            if (aUrl != null && aPath != null) {
                Path dest = libsDir.resolve(aPath.replace("/", File.separator));
                Files.createDirectories(dest.getParent());
                if (!fileValid(dest, aSha, 50)) {
                    try { downloadWithRetry(http, aUrl, dest, null, 0, 1); }
                    catch (Exception e) { System.err.println("[WARN] Lib: " + aPath); }
                }
                if (!aPath.contains("natives")) classpath.add(dest);
            }
            String nKey = nativeKey(lib);
            if (nKey != null) {
                String nUrl  = nestedVal(lib, "\"" + nKey + "\"", "\"url\"");
                String nPath = nestedVal(lib, "\"" + nKey + "\"", "\"path\"");
                if (nUrl != null && nPath != null) {
                    Path dest = libsDir.resolve(nPath.replace("/", File.separator));
                    Files.createDirectories(dest.getParent());
                    if (!fileValid(dest, null, 50)) {
                        try { downloadWithRetry(http, nUrl, dest, null, 0, 1); }
                        catch (Exception e) { System.err.println("[WARN] Native jar: " + nPath); }
                    }
                    if (Files.exists(dest)) extractDlls(dest, nativesDir);
                }
            }
        }
    }

    private static void ensureNatives(HttpClient http, String json, Path libsDir, Path nativesDir) throws Exception {
        forceExtractAllNatives(libsDir, nativesDir);
        String criticalLib = OS_NAME.equals("windows") ? "lwjgl.dll" : "liblwjgl.so";
        if (!Files.exists(nativesDir.resolve(criticalLib))) {
            int libStart = json.indexOf("\"libraries\"");
            if (libStart == -1) return;
            int arrStart = json.indexOf("[", libStart);
            int arrEnd   = findBracket(json, arrStart, '[', ']');
            for (String lib : splitObjects(json.substring(arrStart + 1, arrEnd))) {
                String nKey = nativeKey(lib);
                if (nKey == null) continue;
                String nUrl  = nestedVal(lib, "\"" + nKey + "\"", "\"url\"");
                String nPath = nestedVal(lib, "\"" + nKey + "\"", "\"path\"");
                if (nUrl == null || nPath == null) continue;
                Path dest = libsDir.resolve(nPath.replace("/", File.separator));
                if (!Files.exists(dest)) {
                    try { downloadWithRetry(http, nUrl, dest, null, 0, 1); } catch (Exception ignored) {}
                }
                if (Files.exists(dest)) extractDlls(dest, nativesDir);
            }
        }
    }

    private static void forceExtractAllNatives(Path libsDir, Path nativesDir) {
        String osKey = OS_NAME.equals("windows") ? "natives-windows" : OS_NAME.equals("macos") ? "natives-macos" : "natives-linux";
        try {
            Files.walk(libsDir)
                .filter(p -> p.toString().contains(osKey) && p.toString().endsWith(".jar"))
                .filter(p -> !p.toString().contains("arm64") && !p.toString().contains("x86"))
                .forEach(jar -> extractDlls(jar, nativesDir));
        } catch (Exception e) { System.err.println("[WARN] forceExtract: " + e.getMessage()); }
    }

    private static void extractDlls(Path jar, Path dest) {
        try (ZipFile zf = new ZipFile(jar.toFile())) {
            zf.entries().asIterator().forEachRemaining(entry -> {
                String name = entry.getName();
                if (!entry.isDirectory() && (name.endsWith(".dll") || name.endsWith(".so") || name.endsWith(".dylib")) && !name.contains("META-INF")) {
                    try {
                        Path out = dest.resolve(Paths.get(name).getFileName());
                        if (!Files.exists(out) || Files.size(out) < 100) {
                            try (InputStream in = zf.getInputStream(entry)) {
                                Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                            }
                        }
                    } catch (Exception ignored) {}
                }
            });
        } catch (Exception e) { System.err.println("[WARN] extractDlls: " + jar.getFileName()); }
    }

    // ─── ASSETS ───────────────────────────────────────────────────────────────

    private static String downloadAssets(HttpClient http, String json, Path assetsDir) throws Exception {
        String assetId  = simpleVal(json, "\"assetIndex\"", "\"id\"");
        String assetUrl = simpleVal(json, "\"assetIndex\"", "\"url\"");
        if (assetId == null) return "legacy";
        Path indexDir  = assetsDir.resolve("indexes");
        Path objectDir = assetsDir.resolve("objects");
        Files.createDirectories(indexDir);
        Files.createDirectories(objectDir);
        Path indexFile = indexDir.resolve(assetId + ".json");
        if (!Files.exists(indexFile) && assetUrl != null) {
            try { Files.writeString(indexFile, getWithRetry(http, assetUrl)); } catch (Exception e) { System.err.println("[WARN] Asset index: " + e.getMessage()); }
        }
        if (!Files.exists(indexFile)) return assetId;
        String idx = Files.readString(indexFile);
        List<String[]> toDownload = new ArrayList<>();
        int pos = 0;
        while (true) {
            int hi = idx.indexOf("\"hash\": \"", pos);
            if (hi == -1) break;
            int s = hi + 9, e = idx.indexOf("\"", s);
            String hash = idx.substring(s, e), prefix = hash.substring(0, 2);
            Path dest = objectDir.resolve(prefix).resolve(hash);
            if (!Files.exists(dest) || Files.size(dest) == 0) toDownload.add(new String[]{hash, prefix, dest.toString()});
            pos = e + 1;
        }
        System.out.println("[OnyxClient] Assets to download: " + toDownload.size());
        int batchSize = 16;
        for (int i = 0; i < toDownload.size(); i += batchSize) {
            List<String[]> batch = toDownload.subList(i, Math.min(i + batchSize, toDownload.size()));
            List<Thread> threads = new ArrayList<>();
            for (String[] asset : batch) {
                String hash = asset[0], prefix = asset[1];
                Path dest = Path.of(asset[2]);
                threads.add(Thread.ofVirtual().start(() -> {
                    try {
                        Files.createDirectories(dest.getParent());
                        downloadWithRetry(http, "https://resources.download.minecraft.net/" + prefix + "/" + hash, dest, null, 0, 1);
                    } catch (Exception ignored) {}
                }));
            }
            for (Thread t : threads) t.join();
        }
        System.out.println("[OnyxClient] Assets done.");
        return assetId;
    }

    // ─── RULES ────────────────────────────────────────────────────────────────

    private static boolean passesRules(String lib) {
        int ri = lib.indexOf("\"rules\"");
        if (ri == -1) return true;
        int as = lib.indexOf("[", ri), ae = findBracket(lib, as, '[', ']');
        String rules = lib.substring(as, ae + 1);
        boolean allow = false;
        int pos = 0;
        while (true) {
            int os = rules.indexOf("{", pos);
            if (os == -1) break;
            int oe = findBracket(rules, os, '{', '}');
            String r = rules.substring(os, oe + 1);
            boolean isAllow = r.contains("\"allow\""), hasOs = r.contains("\"os\"");
            if (!hasOs) allow = isAllow;
            else if (r.contains("\"" + OS_NAME + "\"")) allow = isAllow;
            pos = oe + 1;
        }
        return allow;
    }

    private static String nativeKey(String lib) {
        String arch = OS_ARCH_FULL.split("-")[1];
        String[] candidates = arch.equals("x64")
            ? new String[]{"natives-" + OS_NAME, "natives-" + OS_NAME + "-x64"}
            : new String[]{"natives-" + OS_NAME + "-" + arch, "natives-" + OS_NAME};
        for (String c : candidates) if (lib.contains("\"" + c + "\"")) return c;
        return null;
    }

    // ─── HTTP ─────────────────────────────────────────────────────────────────

    private static String getWithRetry(HttpClient http, String url) throws Exception {
        Exception last = null;
        for (int i = 0; i < MAX_RETRIES; i++) {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "OnyxClient/1.0").GET().build();
                return http.send(req, HttpResponse.BodyHandlers.ofString()).body();
            } catch (Exception e) { last = e; Thread.sleep(1000L * (i + 1)); }
        }
        throw last;
    }

    private static void downloadWithRetry(HttpClient http, String url, Path dest,
                                           ProgressBar bar, double from, double to) throws Exception {
        Exception last = null;
        for (int i = 0; i < MAX_RETRIES; i++) {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "OnyxClient/1.0").GET().build();
                HttpResponse<InputStream> resp = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
                long total = resp.headers().firstValueAsLong("content-length").orElse(-1), done = 0;
                Files.createDirectories(dest.getParent());
                try (InputStream in = resp.body(); OutputStream out = Files.newOutputStream(dest)) {
                    byte[] buf = new byte[16384]; int read;
                    while ((read = in.read(buf)) != -1) {
                        out.write(buf, 0, read); done += read;
                        if (bar != null && total > 0) setProgress(bar, from + (to - from) * ((double) done / total));
                    }
                }
                return;
            } catch (Exception e) { last = e; Files.deleteIfExists(dest); Thread.sleep(1000L * (i + 1)); }
        }
        throw last;
    }

    // ─── FILE VALIDATION ──────────────────────────────────────────────────────

    private static boolean fileValid(Path file, String expectedSha1, long minSize) {
        try {
            if (!Files.exists(file) || Files.size(file) < minSize) return false;
            if (expectedSha1 != null && !expectedSha1.isBlank()) return sha1(file).equalsIgnoreCase(expectedSha1);
            return true;
        } catch (Exception e) { return false; }
    }

    private static String sha1(Path file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buf = new byte[8192]; int read;
            while ((read = in.read(buf)) != -1) md.update(buf, 0, read);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static List<Path> mergeClasspathPreferFabric(List<Path> vanillaClasspath, List<Path> fabricClasspath) {
        LinkedHashMap<String, Path> merged = new LinkedHashMap<>();

        for (Path path : fabricClasspath) {
            putClasspathEntry(merged, path, true);
        }
        for (Path path : vanillaClasspath) {
            putClasspathEntry(merged, path, false);
        }

        return new ArrayList<>(merged.values());
    }

    private static void putClasspathEntry(Map<String, Path> merged, Path path, boolean replace) {
        String key = classpathKey(path);
        if (replace || !merged.containsKey(key)) {
            merged.put(key, path);
        }
    }

    private static String classpathKey(Path path) {
        try {
            Path libsDir = MC_DIR.resolve("libraries").toAbsolutePath().normalize();
            Path normalized = path.toAbsolutePath().normalize();
            if (normalized.startsWith(libsDir)) {
                Path relative = libsDir.relativize(normalized);
                int count = relative.getNameCount();
                if (count >= 4) {
                    Path group = relative.subpath(0, count - 3);
                    String artifact = relative.getName(count - 3).toString();
                    return "maven:" + group.toString().replace('\\', '/') + ":" + artifact;
                }
            }
        } catch (Exception ignored) {}

        return "file:" + path.toAbsolutePath().normalize();
    }

    // ─── JSON HELPERS ─────────────────────────────────────────────────────────

    private static String findVersionUrl(String manifest, String version) {
        String search = "\"id\": \"" + version + "\"";
        int idx = manifest.indexOf(search);
        if (idx == -1) return null;
        int ui = manifest.indexOf("\"url\": \"", idx);
        if (ui == -1) return null;
        int s = ui + 8, e = manifest.indexOf("\"", s);
        return manifest.substring(s, e);
    }

    private static String extractClientUrl(String json) {
        int di = json.indexOf("\"downloads\"");
        if (di == -1) return null;
        int ci = json.indexOf("\"client\"", di);
        if (ci == -1) return null;
        int ui = json.indexOf("\"url\"", ci);
        if (ui == -1) return null;
        int s = json.indexOf("\"", ui + 6) + 1, e = json.indexOf("\"", s);
        return json.substring(s, e);
    }

    private static String extractClientSha1(String json) {
        int di = json.indexOf("\"downloads\"");
        if (di == -1) return null;
        int ci = json.indexOf("\"client\"", di);
        if (ci == -1) return null;
        int si = json.indexOf("\"sha1\"", ci);
        if (si == -1) return null;
        int s = json.indexOf("\"", si + 7) + 1, e = json.indexOf("\"", s);
        return json.substring(s, e);
    }

    private static String extractMainClass(String json) {
        int idx = json.indexOf("\"mainClass\"");
        if (idx == -1) return null;
        int s = json.indexOf("\"", idx + 12) + 1, e = json.indexOf("\"", s);
        return json.substring(s, e);
    }

    private static String simpleVal(String json, String section, String key) {
        int si = json.indexOf(section);
        if (si == -1) return null;
        int ob = json.indexOf("{", si);
        if (ob == -1) return null;
        int oe = findBracket(json, ob, '{', '}');
        String block = json.substring(ob, oe + 1);
        int ki = block.indexOf(key);
        if (ki == -1) return null;
        int s = block.indexOf("\"", ki + key.length() + 1) + 1, e = block.indexOf("\"", s);
        return block.substring(s, e);
    }

    private static String nestedVal(String obj, String section, String key) {
        int si = obj.indexOf(section);
        if (si == -1) return null;
        int ob = obj.indexOf("{", si);
        if (ob == -1) return null;
        int oe = findBracket(obj, ob, '{', '}');
        String block = obj.substring(ob, oe + 1);
        int ki = block.indexOf(key);
        if (ki == -1) return null;
        int s = block.indexOf("\"", ki + key.length() + 2) + 1;
        if (s <= 0) return null;
        int e = block.indexOf("\"", s);
        if (e <= s) return null;
        return block.substring(s, e);
    }

    private static List<String> splitObjects(String arr) {
        List<String> res = new ArrayList<>();
        int depth = 0, start = -1;
        for (int i = 0; i < arr.length(); i++) {
            char c = arr.charAt(i);
            if (c == '{') { if (depth++ == 0) start = i; }
            else if (c == '}') { if (--depth == 0 && start != -1) { res.add(arr.substring(start, i + 1)); start = -1; } }
        }
        return res;
    }

    private static int findBracket(String s, int start, char open, char close) {
        int depth = 0;
        for (int i = start; i < s.length(); i++) {
            if (s.charAt(i) == open) depth++;
            else if (s.charAt(i) == close && --depth == 0) return i;
        }
        return s.length() - 1;
    }

    // ─── UI HELPERS ───────────────────────────────────────────────────────────

    private static void setStatus(Label l, String t, String c) {
        Platform.runLater(() -> { l.setText(t); l.setTextFill(Color.web(c)); });
    }
    private static void setProgress(ProgressBar b, double v) {
        Platform.runLater(() -> b.setProgress(Math.min(1.0, Math.max(0.0, v))));
    }
    private static void fail(Label lbl, Button btn, ProgressBar bar, String msg) {
        Platform.runLater(() -> {
            lbl.setText(msg); lbl.setTextFill(Color.web("#f87171"));
            btn.setDisable(false); bar.setVisible(false); bar.setProgress(0);
        });
    }
}
