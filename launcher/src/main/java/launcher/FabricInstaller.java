package launcher;

import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.paint.Color;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.*;

public class FabricInstaller {

    private static final Path BASE_DIR   = Paths.get(System.getProperty("user.home"), ".onyxclient");
    private static final Path MC_DIR     = BASE_DIR.resolve("minecraft");
    private static final Path MODS_DIR   = MC_DIR.resolve("mods");
    private static final Path FABRIC_DIR = BASE_DIR.resolve("fabric");

    // Fabric meta API
    private static final String FABRIC_META = "https://meta.fabricmc.net/v2";

    // OnyxClient mod - prebuilt JAR hosted on GitHub releases
    // We'll build it locally from source instead
    private static final String MOD_VERSION = "1.0.0";
    private static final String MOD_JAR_NAME = "onyxclient-" + MOD_VERSION + ".jar";
    private static final Map<String, String> PINNED_SAFE_LOADERS = Map.of(
        "1.21.1", "0.16.14"
    );

    public static boolean isFabricInstalled(String mcVersion) {
        return getInstalledStableFabricVersion(mcVersion) != null;
    }

    /** Returns the installed stable Fabric version ID, or null if not installed */
    public static String getInstalledStableFabricVersion(String mcVersion) {
        try {
            // Look for fabric-loader-X.Y.Z-mcVersion in versions folder
            // Only return stable versions (not 0.19.x which changed namespace)
            Path versionsDir = MC_DIR.resolve("versions");
            if (!Files.exists(versionsDir)) return null;
            return Files.list(versionsDir)
                .map(p -> p.getFileName().toString())
                .filter(name -> name.startsWith("fabric-loader-") && name.endsWith("-" + mcVersion))
                .filter(name -> isCompatibleLoaderVersion(extractLoaderVersionFromVersionId(name)))
                .findFirst()
                .orElse(null);
        } catch (Exception e) { return null; }
    }

    /** Only installs/updates the mod JAR without re-downloading Fabric */
    public static void installModOnly(String mcVersion, ProgressBar bar, Label status) throws Exception {
            setStatus(status, "🔨  Aktualizacja OnyxClient mod...", "#a78bfa");
            Path modJar = buildModJarWithGradle(mcVersion);
            Files.createDirectories(MODS_DIR);
            installManagedMod(modJar);

            // Remove any duplicate/old fabric-api
            HttpClient http = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .connectTimeout(java.time.Duration.ofSeconds(15))
                .build();
            downloadFabricApi(http, mcVersion);
            setStatus(status, "✅  Mod zaktualizowany!", "#4ade80");
    }

    public static boolean isModInstalled() {
        try {
            if (!Files.exists(MODS_DIR)) return false;
            return Files.list(MODS_DIR)
                .anyMatch(p -> p.getFileName().toString().startsWith("onyxclient"));
        } catch (Exception e) { return false; }
    }

    /**
     * Full setup: install Fabric + build & install OnyxClient mod.
     * Returns the Fabric version ID to use for launching.
     */
    public static String setup(String mcVersion, ProgressBar bar, Label status) throws Exception {
        HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .connectTimeout(java.time.Duration.ofSeconds(15))
            .build();

        Files.createDirectories(MODS_DIR);
        Files.createDirectories(FABRIC_DIR);
        cleanIncompatibleState(mcVersion);

        // ── 1. Get latest Fabric loader version ──────────────────────────────
        setStatus(status, "🔍  Pobieranie wersji Fabric Loader...", "#a78bfa");
        setProgress(bar, 0.05);

        String loadersJson = get(http, FABRIC_META + "/versions/loader/" + mcVersion);

        // Find latest STABLE loader that uses intermediary namespace (< 0.19.x)
        // Fabric Loader 0.19.x changed to "official" namespace - incompatible with all Fabric API
        String loaderVersion = resolveCompatibleLoaderVersion(loadersJson, mcVersion);
        if (loaderVersion == null) {
            throw new Exception("Brak kompatybilnej wersji Fabric Loader dla " + mcVersion);
        }

        System.out.println("[OnyxClient] Using Fabric Loader: " + loaderVersion);

        // Remove any other fabric-loader versions to prevent duplicates
        cleanOldFabricLoaders(loaderVersion);

        String fabricVersionId = "fabric-loader-" + loaderVersion + "-" + mcVersion;
        setStatus(status, "📦  Fabric Loader: " + loaderVersion, "#a78bfa");
        setProgress(bar, 0.10);

        // ── 2. Download Fabric version JSON ──────────────────────────────────
        Path versionDir = MC_DIR.resolve("versions").resolve(fabricVersionId);
        Files.createDirectories(versionDir);
        Path versionJson = versionDir.resolve(fabricVersionId + ".json");

        if (!Files.exists(versionJson)) {
            setStatus(status, "📥  Pobieranie profilu Fabric...", "#a78bfa");
            String profileUrl = FABRIC_META + "/versions/loader/" + mcVersion + "/" + loaderVersion + "/profile/json";
            String profileJson = get(http, profileUrl);
            // Fix: update id field to match our version id
            profileJson = profileJson.replace("\"id\":", "\"id\": \"" + fabricVersionId + "\", \"_orig_id\":");
            Files.writeString(versionJson, profileJson);
        }
        setProgress(bar, 0.20);

        // ── 3. Download Fabric libraries ─────────────────────────────────────
        setStatus(status, "📦  Pobieranie bibliotek Fabric...", "#a78bfa");
        downloadFabricLibraries(http, versionJson, bar);
        setProgress(bar, 0.55);

        // ── 4. Build OnyxClient mod JAR ──────────────────────────────────────
        setStatus(status, "🔨  Budowanie OnyxClient mod...", "#a78bfa");
        Path modJar = buildModJarWithGradle(mcVersion);
        setProgress(bar, 0.80);

        // ── 5. Install mod to mods folder ────────────────────────────────────
        setStatus(status, "📂  Instalowanie OnyxClient mod...", "#a78bfa");
        installManagedMod(modJar);

        // ── 5b. Download Fabric API (required by OnyxClient mod) ─────────────
        setStatus(status, "📦  Pobieranie Fabric API...", "#a78bfa");
        downloadFabricApi(http, mcVersion);
        setProgress(bar, 0.90);

        setStatus(status, "✅  Fabric + OnyxClient mod zainstalowany!", "#4ade80");
        return fabricVersionId;
    }

    private static void downloadFabricApi(HttpClient http, String mcVersion) {
        try {
            // Fabric API versions compatible with Fabric Loader 0.19.x
            java.util.Map<String, String> apiVersions = new java.util.LinkedHashMap<>();
            apiVersions.put("1.21.1", "0.116.1+1.21.1");
            apiVersions.put("1.21.4", "0.115.0+1.21.4");
            apiVersions.put("1.21.5", "0.119.0+1.21.5");
            apiVersions.put("1.20.4", "0.97.0+1.20.4");
            apiVersions.put("1.19.4", "0.87.2+1.19.4");
            apiVersions.put("1.18.2", "0.77.0+1.18.2");
            apiVersions.put("1.16.5", "0.42.0+1.16");
            apiVersions.put("1.12.2", "");  // no fabric api for 1.12.2

            String apiVer = apiVersions.getOrDefault(mcVersion, "0.107.0+1.21.1");
            if (apiVer.isEmpty()) return; // version doesn't support fabric api

            // Remove old/incompatible fabric api jars first
            try {
                Files.list(MODS_DIR)
                    .filter(p -> p.getFileName().toString().startsWith("fabric-api"))
                    .forEach(p -> { try { Files.delete(p); } catch (Exception ignored) {} });
            } catch (Exception ignored) {}

            Path dest = MODS_DIR.resolve("fabric-api-" + apiVer + ".jar");
            if (Files.exists(dest) && Files.size(dest) > 100_000) return;

            String url = "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/"
                + apiVer + "/fabric-api-" + apiVer + ".jar";
            downloadFile(http, url, dest);
            System.out.println("[OnyxClient] Fabric API " + apiVer + " downloaded: " + Files.size(dest) + " bytes");
        } catch (Exception e) {
            System.err.println("[OnyxClient] Fabric API download failed: " + e.getMessage());
        }
    }

    // ─── FABRIC LIBRARIES ─────────────────────────────────────────────────────

    private static void downloadFabricLibraries(HttpClient http, Path versionJsonFile,
                                                  ProgressBar bar) throws Exception {
        String json = Files.readString(versionJsonFile);
        Path libsDir = MC_DIR.resolve("libraries");
        Files.createDirectories(libsDir);

        // Parse libraries array
        int libStart = json.indexOf("\"libraries\"");
        if (libStart == -1) return;
        int arrStart = json.indexOf("[", libStart);
        int arrEnd   = findBracket(json, arrStart, '[', ']');
        String libsArr = json.substring(arrStart + 1, arrEnd);

        // Find all "url" + "name" pairs
        int pos = 0, done = 0;
        while (true) {
            int nameIdx = libsArr.indexOf("\"name\":", pos);
            if (nameIdx == -1) break;
            int ns = libsArr.indexOf("\"", nameIdx + 7) + 1;
            int ne = libsArr.indexOf("\"", ns);
            String name = libsArr.substring(ns, ne);

            int urlIdx = libsArr.indexOf("\"url\":", pos);
            String baseUrl = "https://maven.fabricmc.net/";
            if (urlIdx != -1 && urlIdx < nameIdx + 200) {
                int us = libsArr.indexOf("\"", urlIdx + 6) + 1;
                int ue = libsArr.indexOf("\"", us);
                baseUrl = libsArr.substring(us, ue);
            }

            // Convert maven name to path: group:artifact:version → group/artifact/version/artifact-version.jar
            String jarPath = mavenToPath(name);
            if (jarPath != null) {
                Path dest = libsDir.resolve(jarPath.replace("/", File.separator));
                if (!Files.exists(dest) || Files.size(dest) < 100) {
                    Files.createDirectories(dest.getParent());
                    String url = baseUrl + (baseUrl.endsWith("/") ? "" : "/") + jarPath;
                    try {
                        downloadFile(http, url, dest);
                    } catch (Exception e) {
                        // Try fallback maven central
                        try {
                            downloadFile(http, "https://repo1.maven.org/maven2/" + jarPath, dest);
                        } catch (Exception ignored) {}
                    }
                }
            }
            pos = nameIdx + 1;
            done++;
        }
    }

    private static String mavenToPath(String name) {
        try {
            String[] parts = name.split(":");
            if (parts.length < 3) return null;
            String group   = parts[0].replace(".", "/");
            String artifact = parts[1];
            String version  = parts[2];
            return group + "/" + artifact + "/" + version + "/" + artifact + "-" + version + ".jar";
        } catch (Exception e) { return null; }
    }

    // ─── BUILD MOD JAR ────────────────────────────────────────────────────────

    /**
     * Builds mod using Gradle (preferred) - produces correct remapped JAR.
     */
    private static Path buildModJarWithGradle(String mcVersion) throws Exception {
        Path modDir = findModDir();
        Path buildDir = BASE_DIR.resolve("mod-build");
        Files.createDirectories(buildDir);

        Path bundledJar = extractBundledModJar(buildDir);
        if (bundledJar != null) {
            System.out.println("[OnyxMod] Using bundled JAR: " + bundledJar);
            return bundledJar;
        }

        // Check if pre-built JAR exists in mod/build/libs
        Path gradleOutput = modDir.resolve("build").resolve("libs");
        Path existing = selectPreferredModJar(gradleOutput);
        if (existing != null) {
            System.out.println("[OnyxMod] Using pre-built JAR: " + existing);
            return existing;
        }

        // Try to build with Gradle
        String gradle = findGradle();
        if (gradle != null && hasModSource(modDir)) {
            System.out.println("[OnyxMod] Building with Gradle: " + gradle);
            ProcessBuilder pb = new ProcessBuilder(gradle, "build", "remapJar", "--no-daemon", "-q");
            pb.directory(modDir.toFile());
            pb.redirectErrorStream(true);
            pb.redirectOutput(buildDir.resolve("gradle-build.log").toFile());
            Process proc = pb.start();
            proc.waitFor();

            Path built = selectPreferredModJar(gradleOutput);
            if (proc.exitValue() == 0 && built != null) {
                System.out.println("[OnyxMod] Gradle build OK: " + Files.size(built) + " bytes");
                return built;
            }
            System.err.println("[OnyxMod] Gradle build failed, check: " + buildDir.resolve("gradle-build.log"));
        }

        // Fallback to javac
        if (hasModSource(modDir)) {
            return buildModJar(mcVersion);
        }

        throw new FileNotFoundException("Nie znaleziono wbudowanego moda ani źródeł do jego zbudowania.");
    }

    private static String findGradle() {
        // Check common locations
        String[] candidates = {"gradle", "gradle.bat",
            "C:\\ProgramData\\chocolatey\\bin\\gradle.bat",
            "C:\\Gradle\\bin\\gradle.bat",
            System.getProperty("user.home") + "\\.gradle\\wrapper\\dists\\gradle-9.4.1-bin\\gradle-9.4.1\\bin\\gradle.bat"
        };
        for (String c : candidates) {
            try {
                Path p = java.nio.file.Paths.get(c);
                if (Files.exists(p)) return p.toString();
                // Try as command on PATH
                ProcessBuilder pb = new ProcessBuilder(c, "--version");
                pb.redirectErrorStream(true);
                Process proc = pb.start();
                proc.waitFor(3, java.util.concurrent.TimeUnit.SECONDS);
                if (proc.exitValue() == 0) return c;
            } catch (Exception ignored) {}
        }
        return null;
    }

    /**
     * Builds mod using javac (fallback).
     */
    private static Path buildModJar(String mcVersion) throws Exception {
        // Find mod directory - try relative to launcher jar, then absolute paths
        Path modDir = findModDir();
        Path buildDir  = BASE_DIR.resolve("mod-build");
        Path jarPath   = buildDir.resolve(MOD_JAR_NAME);

        Files.createDirectories(buildDir);

        System.out.println("[OnyxMod] Mod source dir: " + modDir);
        System.out.println("[OnyxMod] Mod dir exists: " + Files.exists(modDir));

        if (!hasModSource(modDir)) {
            throw new FileNotFoundException("Brak źródeł moda w " + modDir.toAbsolutePath());
        }

        // Try Gradle first
        if (tryBuildWithGradle(modDir, buildDir, jarPath)) {
            return jarPath;
        }

        // Fallback: compile with javac
        return buildWithJavac(modDir, buildDir, jarPath, mcVersion);
    }

    private static Path findModDir() {
        // Try multiple locations
        String[] candidates = {
            "MinecraftClient/mod",
            "../MinecraftClient/mod",
            "../../MinecraftClient/mod",
            System.getProperty("user.dir") + "/MinecraftClient/mod",
            System.getProperty("user.dir") + "/../MinecraftClient/mod",
        };
        for (String c : candidates) {
            Path p = Paths.get(c).normalize();
            if (Files.exists(p.resolve("src/main/java"))) {
                return p;
            }
        }
        // Last resort: search from user.dir
        try {
            Path base = Paths.get(System.getProperty("user.dir"));
            // Walk up to find OnyxClient root
            Path cur = base;
            for (int i = 0; i < 5; i++) {
                Path candidate = cur.resolve("MinecraftClient/mod");
                if (Files.exists(candidate.resolve("src/main/java"))) return candidate;
                if (cur.getParent() != null) cur = cur.getParent();
            }
        } catch (Exception ignored) {}
        return Paths.get("MinecraftClient/mod");
    }

    private static boolean tryBuildWithGradle(Path modDir, Path buildDir, Path jarPath) {
        try {
            // Check for gradle wrapper
            Path gradlew = modDir.resolve("gradlew.bat");
            if (!Files.exists(gradlew)) return false;

            ProcessBuilder pb = new ProcessBuilder(
                gradlew.toAbsolutePath().toString(), "build", "remapJar", "--no-daemon"
            );
            pb.directory(modDir.toFile());
            pb.redirectErrorStream(true);
            pb.redirectOutput(buildDir.resolve("gradle.log").toFile());
            Process p = pb.start();
            p.waitFor();

            // Find built jar
            Path builtJar = modDir.resolve("build").resolve("libs").resolve(MOD_JAR_NAME);
            if (isValidFabricModJar(builtJar)) {
                Files.copy(builtJar, jarPath, StandardCopyOption.REPLACE_EXISTING);
                return true;
            }
        } catch (Exception e) {
            System.err.println("[OnyxMod] Gradle build failed: " + e.getMessage());
        }
        return false;
    }

    private static Path buildWithJavac(Path modDir, Path buildDir, Path jarPath, String mcVersion) throws Exception {
        Path modSrcDir  = modDir.resolve("src").resolve("main").resolve("java");
        Path modResDir  = modDir.resolve("src").resolve("main").resolve("resources");
        Path classesDir = buildDir.resolve("classes");
        Files.createDirectories(classesDir);

        // Always rebuild - don't skip
        // Find all .java source files
        java.util.List<String> sources = new java.util.ArrayList<>();
        if (Files.exists(modSrcDir)) {
            Files.walk(modSrcDir)
                .filter(p -> p.toString().endsWith(".java"))
                .forEach(p -> sources.add(p.toAbsolutePath().toString()));
        }

        System.out.println("[OnyxMod] Found " + sources.size() + " source files in: " + modSrcDir.toAbsolutePath());

        if (sources.isEmpty()) {
            throw new FileNotFoundException("Brak plików źródłowych moda w " + modSrcDir.toAbsolutePath());
        }

        String cp = buildFabricClasspath(mcVersion);
        System.out.println("[OnyxMod] Classpath entries: " + cp.split(java.util.regex.Pattern.quote(File.pathSeparator)).length);

        java.util.List<String> javacCmd = new java.util.ArrayList<>();
        javacCmd.add(getJavac());
        javacCmd.add("-d"); javacCmd.add(classesDir.toAbsolutePath().toString());
        javacCmd.add("--release"); javacCmd.add("21");
        javacCmd.add("-proc:none");
        javacCmd.add("-nowarn"); // suppress warnings
        if (!cp.isEmpty()) { javacCmd.add("-cp"); javacCmd.add(cp); }
        javacCmd.addAll(sources);

        ProcessBuilder pb = new ProcessBuilder(javacCmd);
        pb.redirectErrorStream(true);
        Path compileLog = buildDir.resolve("compile.log");
        pb.redirectOutput(compileLog.toFile());
        Process proc = pb.start();
        int exitCode = proc.waitFor();

        System.out.println("[OnyxMod] Compile exit code: " + exitCode);
        if (exitCode != 0) {
            try {
                java.util.List<String> logLines = Files.readAllLines(compileLog);
                logLines.stream().limit(20).forEach(l -> System.err.println("[OnyxMod] " + l));
            } catch (Exception ignored) {}
            throw new IOException("Kompilacja moda nie powiodła się. Szczegóły: " + compileLog.toAbsolutePath());
        }

        // Package into JAR
        try (ZipOutputStream zout = new ZipOutputStream(Files.newOutputStream(jarPath))) {
            if (Files.exists(classesDir)) {
                Files.walk(classesDir)
                    .filter(p -> !Files.isDirectory(p))
                    .forEach(p -> {
                        try {
                            String entryName = classesDir.relativize(p).toString().replace("\\", "/");
                            zout.putNextEntry(new ZipEntry(entryName));
                            Files.copy(p, zout);
                            zout.closeEntry();
                        } catch (Exception ignored) {}
                    });
            }
            if (Files.exists(modResDir)) {
                Files.walk(modResDir)
                    .filter(p -> !Files.isDirectory(p))
                    .forEach(p -> {
                        try {
                            String entryName = modResDir.relativize(p).toString().replace("\\", "/");
                            zout.putNextEntry(new ZipEntry(entryName));
                            Files.copy(p, zout);
                            zout.closeEntry();
                        } catch (Exception ignored) {}
                    });
            }
        }

        long size = Files.exists(jarPath) ? Files.size(jarPath) : 0;
        System.out.println("[OnyxMod] Built JAR size: " + size + " bytes");
        validateFabricModJar(jarPath);
        return jarPath;
    }

    private static String buildFabricClasspath(String mcVersion) {
        java.util.List<String> jars = new java.util.ArrayList<>();
        Path libsDir = MC_DIR.resolve("libraries");
        try {
            if (Files.exists(libsDir)) {
                Files.walk(libsDir)
                    .filter(p -> p.toString().endsWith(".jar"))
                    .filter(p -> {
                        String s = p.toString().replace("\\", "/");
                        // EXCLUDE fabric-loader entirely from compilation classpath
                        // (it's added separately via getFabricClasspath with version filter)
                        if (s.contains("net/fabricmc/fabric-loader")) return false;
                        return s.contains("fabric") || s.contains("minecraft");
                    })
                    .forEach(p -> jars.add(p.toAbsolutePath().toString()));
            }
            Path clientJar = MC_DIR.resolve("versions").resolve(mcVersion).resolve(mcVersion + ".jar");
            if (Files.exists(clientJar)) jars.add(clientJar.toAbsolutePath().toString());
        } catch (Exception ignored) {}
        return String.join(File.pathSeparator, jars);
    }

    /** Force removes ALL unstable (0.19.x) Fabric Loader versions before launch */
    public static void forceRemoveUnstableFabric() {
        try {
            Path loaderDir = MC_DIR.resolve("libraries").resolve("net").resolve("fabricmc").resolve("fabric-loader");
            if (Files.exists(loaderDir)) {
                Files.list(loaderDir).forEach(vDir -> {
                    String name = vDir.getFileName().toString();
                    if (!isCompatibleLoaderVersion(name)) {
                        try { deleteDir(vDir); System.out.println("[OnyxClient] Force removed: " + name); }
                        catch (Exception ignored) {}
                    }
                });
            }
            Path versionsDir = MC_DIR.resolve("versions");
            if (Files.exists(versionsDir)) {
                Files.list(versionsDir).forEach(vDir -> {
                    String name = vDir.getFileName().toString();
                    if (name.startsWith("fabric-loader-") &&
                        !isCompatibleLoaderVersion(extractLoaderVersionFromVersionId(name))) {
                        try { deleteDir(vDir); System.out.println("[OnyxClient] Force removed version: " + name); }
                        catch (Exception ignored) {}
                    }
                });
            }
        } catch (Exception e) {
            System.err.println("[OnyxClient] forceRemoveUnstableFabric: " + e.getMessage());
        }
    }

    /** Removes all fabric-loader versions except the specified one */
    private static void cleanOldFabricLoaders(String keepVersion) {
        try {
            Path loaderDir = MC_DIR.resolve("libraries").resolve("net").resolve("fabricmc").resolve("fabric-loader");
            if (!Files.exists(loaderDir)) return;
            Files.list(loaderDir).forEach(versionDir -> {
                String name = versionDir.getFileName().toString();
                if (!name.equals(keepVersion)) {
                    try {
                        deleteDir(versionDir);
                        System.out.println("[OnyxClient] Removed old fabric-loader: " + name);
                    } catch (Exception ignored) {}
                }
            });
            // Also remove old version profiles
            Path versionsDir = MC_DIR.resolve("versions");
            if (Files.exists(versionsDir)) {
                Files.list(versionsDir).forEach(vDir -> {
                    String name = vDir.getFileName().toString();
                    if (name.startsWith("fabric-loader-") && !name.contains(keepVersion)) {
                        try {
                            deleteDir(vDir);
                            System.out.println("[OnyxClient] Removed old fabric version: " + name);
                        } catch (Exception ignored) {}
                    }
                });
            }
        } catch (Exception e) {
            System.err.println("[OnyxClient] cleanOldFabricLoaders: " + e.getMessage());
        }
    }

    private static void deleteDir(Path dir) throws Exception {
        if (!Files.exists(dir)) return;
        Files.walk(dir).sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
            try { Files.delete(p); } catch (Exception ignored) {}
        });
    }

    private static String getJavac() {
        String javaHome = System.getProperty("java.home");
        Path javac = Paths.get(javaHome, "bin", "javac");
        if (Files.exists(javac)) return javac.toString();
        Path javac2 = Paths.get(javaHome, "..", "bin", "javac");
        if (Files.exists(javac2)) return javac2.normalize().toString();
        return "javac";
    }

    // ─── LAUNCH WITH FABRIC ───────────────────────────────────────────────────

    /**
     * Returns the main class for Fabric (knot launcher).
     */
    public static String getFabricMainClass() {
        return "net.fabricmc.loader.impl.launch.knot.KnotClient";
    }

    /**
     * Returns extra JVM args needed for Fabric.
     */
    public static java.util.List<String> getFabricJvmArgs(String mcVersion) {
        java.util.List<String> args = new java.util.ArrayList<>();
        // Fabric needs the game dir and version
        args.add("-Dfabric.gameVersion=" + mcVersion);
        args.add("-Dfabric.development=false");
        return args;
    }

    /**
     * Returns extra classpath entries for Fabric (loader jars).
     */
    public static java.util.List<Path> getFabricClasspath(String fabricVersionId) {
        java.util.LinkedHashSet<Path> paths = new java.util.LinkedHashSet<>();
        Path libsDir = MC_DIR.resolve("libraries");
        Path versionJson = MC_DIR.resolve("versions")
            .resolve(fabricVersionId)
            .resolve(fabricVersionId + ".json");

        try {
            if (!Files.exists(versionJson) || !Files.exists(libsDir)) {
                return new java.util.ArrayList<>(paths);
            }

            String json = Files.readString(versionJson);
            int libStart = json.indexOf("\"libraries\"");
            if (libStart == -1) return new java.util.ArrayList<>(paths);

            int arrStart = json.indexOf("[", libStart);
            int arrEnd = findBracket(json, arrStart, '[', ']');
            String libsArr = json.substring(arrStart + 1, arrEnd);

            int pos = 0;
            while (true) {
                int nameIdx = libsArr.indexOf("\"name\":", pos);
                if (nameIdx == -1) break;

                int ns = libsArr.indexOf("\"", nameIdx + 7) + 1;
                int ne = libsArr.indexOf("\"", ns);
                String name = libsArr.substring(ns, ne);

                String jarPath = mavenToPath(name);
                if (jarPath != null) {
                    Path dest = libsDir.resolve(jarPath.replace("/", File.separator));
                    if (Files.exists(dest)) {
                        paths.add(dest);
                    }
                }

                pos = nameIdx + 1;
            }
        } catch (Exception ignored) {}
        return new java.util.ArrayList<>(paths);
    }

    // ─── HTTP HELPERS ─────────────────────────────────────────────────────────

    private static String get(HttpClient http, String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
            .header("User-Agent", "OnyxClient/1.0").GET().build();
        return http.send(req, HttpResponse.BodyHandlers.ofString()).body();
    }

    private static void downloadFile(HttpClient http, String url, Path dest) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
            .header("User-Agent", "OnyxClient/1.0").GET().build();
        HttpResponse<InputStream> resp = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream in = resp.body(); OutputStream out = Files.newOutputStream(dest)) {
            in.transferTo(out);
        }
    }

    private static void cleanIncompatibleState(String mcVersion) {
        forceRemoveUnstableFabric();
        try {
            if (Files.exists(MODS_DIR)) {
                Files.list(MODS_DIR)
                    .filter(p -> p.getFileName().toString().startsWith("onyxclient"))
                    .filter(p -> !isValidFabricModJar(p))
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                            System.out.println("[OnyxClient] Removed invalid mod JAR: " + p.getFileName());
                        } catch (Exception ignored) {}
                    });
            }
        } catch (Exception e) {
            System.err.println("[OnyxClient] cleanIncompatibleState: " + e.getMessage());
        }
    }

    private static Path installManagedMod(Path modJar) throws Exception {
        validateFabricModJar(modJar);
        removeManagedMods("onyxclient");

        Path dest = MODS_DIR.resolve(MOD_JAR_NAME);
        Files.copy(modJar, dest, StandardCopyOption.REPLACE_EXISTING);
        validateFabricModJar(dest);
        return dest;
    }

    private static void removeManagedMods(String prefix) {
        try {
            if (!Files.exists(MODS_DIR)) return;
            Files.list(MODS_DIR)
                .filter(p -> p.getFileName().toString().startsWith(prefix))
                .forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                });
        } catch (Exception ignored) {}
    }

    private static Path extractBundledModJar(Path buildDir) throws Exception {
        try (InputStream in = FabricInstaller.class.getResourceAsStream("/mods/" + MOD_JAR_NAME)) {
            if (in == null) return null;

            Path bundledJar = buildDir.resolve("bundled-" + MOD_JAR_NAME);
            Files.copy(in, bundledJar, StandardCopyOption.REPLACE_EXISTING);
            validateFabricModJar(bundledJar);
            return bundledJar;
        }
    }

    private static Path selectPreferredModJar(Path gradleOutput) throws Exception {
        if (!Files.exists(gradleOutput)) return null;

        try (Stream<Path> jars = Files.list(gradleOutput)) {
            return jars
                .filter(p -> p.getFileName().toString().startsWith("onyxclient"))
                .filter(p -> p.getFileName().toString().endsWith(".jar"))
                .filter(p -> !p.getFileName().toString().contains("sources"))
                .filter(p -> !p.getFileName().toString().contains("-dev"))
                .filter(FabricInstaller::isValidFabricModJar)
                .sorted(Comparator.comparingInt(FabricInstaller::modJarPriority))
                .findFirst()
                .orElse(null);
        }
    }

    private static int modJarPriority(Path jar) {
        return jar.getFileName().toString().equals(MOD_JAR_NAME) ? 0 : 1;
    }

    private static boolean hasModSource(Path modDir) {
        return Files.exists(modDir.resolve("src").resolve("main").resolve("java")) &&
               Files.exists(modDir.resolve("src").resolve("main").resolve("resources").resolve("fabric.mod.json"));
    }

    private static boolean isValidFabricModJar(Path jar) {
        try {
            if (!Files.exists(jar) || Files.size(jar) < 1024) return false;
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                return zip.getEntry("fabric.mod.json") != null;
            }
        } catch (Exception e) {
            return false;
        }
    }

    private static void validateFabricModJar(Path jar) throws Exception {
        if (!isValidFabricModJar(jar)) {
            throw new IOException("Niepoprawny JAR moda: " + jar.toAbsolutePath());
        }
    }

    private static String extractLoaderVersionFromVersionId(String versionId) {
        if (versionId == null || versionId.isBlank()) return null;
        String[] parts = versionId.split("-");
        return parts.length >= 3 ? parts[2] : null;
    }

    private static boolean isCompatibleLoaderVersion(String loaderVersion) {
        if (loaderVersion == null || loaderVersion.isBlank()) return false;
        try {
            String[] parts = loaderVersion.split("\\.");
            int major = Integer.parseInt(parts[0]);
            int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            return major == 0 && minor <= 18;
        } catch (Exception e) {
            return false;
        }
    }

    // ─── JSON HELPERS ─────────────────────────────────────────────────────────

    private static String extractFirstVersion(String json) {
        // Fabric meta returns array of loaders, first is latest
        int idx = json.indexOf("\"version\":");
        if (idx == -1) return null;
        int s = json.indexOf("\"", idx + 10) + 1;
        int e = json.indexOf("\"", s);
        return json.substring(s, e);
    }

    private static String resolveCompatibleLoaderVersion(String json, String mcVersion) {
        String pinned = PINNED_SAFE_LOADERS.get(mcVersion);
        if (pinned != null && !pinned.isBlank()) {
            System.out.println("[OnyxClient] Using pinned compatible loader for " + mcVersion + ": " + pinned);
            return pinned;
        }
        return extractCompatibleLoaderVersion(json);
    }

    /**
     * Finds the latest Fabric Loader version that uses intermediary namespace.
     * Fabric Loader 0.19.x switched to "official" namespace - incompatible with all Fabric API.
     * We need 0.16.x or 0.18.x (stable, intermediary-based).
     */
    private static String extractCompatibleLoaderVersion(String json) {
        int pos = 0;
        while (true) {
            int loaderIdx = json.indexOf("\"loader\":", pos);
            if (loaderIdx == -1) break;
            int objStart = json.indexOf("{", loaderIdx);
            if (objStart == -1) break;
            int objEnd = findBracket(json, objStart, '{', '}');
            String loaderObj = json.substring(objStart, objEnd + 1);

            int vIdx = loaderObj.indexOf("\"version\":");
            if (vIdx == -1) { pos = objEnd + 1; continue; }
            int s = loaderObj.indexOf("\"", vIdx + 10) + 1;
            int e = loaderObj.indexOf("\"", s);
            String version = loaderObj.substring(s, e);

            // Skip loaders that switched away from the intermediary-compatible runtime.
            if (!isCompatibleLoaderVersion(version)) { pos = objEnd + 1; continue; }

            // Take first non-0.19 version (stable preferred)
            boolean isStable = loaderObj.contains("\"stable\": true") || loaderObj.contains("\"stable\":true");
            if (isStable) {
                System.out.println("[OnyxClient] Found compatible stable loader: " + version);
                return version;
            }
            pos = objEnd + 1;
        }

        // Fallback: any intermediary-compatible version
        pos = 0;
        while (true) {
            int loaderIdx = json.indexOf("\"loader\":", pos);
            if (loaderIdx == -1) break;
            int objStart = json.indexOf("{", loaderIdx);
            if (objStart == -1) break;
            int objEnd = findBracket(json, objStart, '{', '}');
            String loaderObj = json.substring(objStart, objEnd + 1);
            int vIdx = loaderObj.indexOf("\"version\":");
            if (vIdx == -1) { pos = objEnd + 1; continue; }
            int s = loaderObj.indexOf("\"", vIdx + 10) + 1;
            int e = loaderObj.indexOf("\"", s);
            String version = loaderObj.substring(s, e);
            if (isCompatibleLoaderVersion(version)) {
                System.out.println("[OnyxClient] Found compatible loader (fallback): " + version);
                return version;
            }
            pos = objEnd + 1;
        }
        return null;
    }

    private static String extractFirstStableVersion(String json) {
        // Parse loader entries - find first where stable=true AND version < 0.19
        int pos = 0;
        while (true) {
            int loaderIdx = json.indexOf("\"loader\":", pos);
            if (loaderIdx == -1) break;
            int objStart = json.indexOf("{", loaderIdx);
            if (objStart == -1) break;
            int objEnd = findBracket(json, objStart, '{', '}');
            String loaderObj = json.substring(objStart, objEnd + 1);

            // Get version
            int vIdx = loaderObj.indexOf("\"version\":");
            if (vIdx == -1) { pos = objEnd + 1; continue; }
            int s = loaderObj.indexOf("\"", vIdx + 10) + 1;
            int e = loaderObj.indexOf("\"", s);
            String version = loaderObj.substring(s, e);

            // Check stable flag
            boolean isStable = loaderObj.contains("\"stable\": true") || loaderObj.contains("\"stable\":true");

            if (isStable && isCompatibleLoaderVersion(version)) {
                System.out.println("[OnyxClient] Selected stable Fabric Loader: " + version);
                return version;
            }
            pos = objEnd + 1;
        }
        return null;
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
        if (l != null) Platform.runLater(() -> { l.setText(t); l.setTextFill(Color.web(c)); });
    }

    private static void setProgress(ProgressBar b, double v) {
        if (b != null) Platform.runLater(() -> b.setProgress(v));
    }
}
