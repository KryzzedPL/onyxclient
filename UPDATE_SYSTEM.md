# 🔄 System Auto-Update OnyxClient

## Jak to działa?

1. **Launcher sprawdza aktualizacje** przy starcie (w tle)
2. Jeśli dostępna jest nowa wersja, **pokazuje powiadomienie** w prawym górnym rogu
3. Użytkownik klika **"Zaktualizuj teraz"**
4. Launcher **pobiera nową wersję** i pokazuje pasek postępu
5. Po zakończeniu, użytkownik **restartuje launcher**
6. **Gotowe!** Nowa wersja jest zainstalowana

## 📋 Konfiguracja

### Opcja 1: GitHub Releases (ZALECANE)

1. **Utwórz repozytorium GitHub** dla OnyxClient
2. **Dodaj plik `version.json`** do głównego katalogu repo:
   ```json
   {
     "version": "1.0.1",
     "downloadUrl": "https://github.com/TWOJ_USERNAME/onyxclient/releases/download/v1.0.1/OnyxClient.jar",
     "changelog": "✨ Co nowego:\n- Naprawiono bug X\n- Dodano feature Y"
   }
   ```

3. **Włącz GitHub Pages**:
   - Settings → Pages → Source: main branch
   - URL będzie: `https://TWOJ_USERNAME.github.io/onyxclient/version.json`

4. **Zaktualizuj URL w UpdateChecker.java**:
   ```java
   private static final String VERSION_CHECK_URL = 
       "https://TWOJ_USERNAME.github.io/onyxclient/version.json";
   ```

5. **Twórz release na GitHub**:
   ```bash
   # Zbuduj launcher
   cd MinecraftClient/launcher
   mvn clean package
   
   # Plik będzie w: target/launcher-1.0.0.jar
   # Zmień nazwę na OnyxClient.jar
   
   # Utwórz release na GitHub:
   # - Idź do Releases → Create new release
   # - Tag: v1.0.1
   # - Upload: OnyxClient.jar
   # - Publish release
   ```

6. **Zaktualizuj version.json**:
   - Zmień `version` na nową (np. "1.0.2")
   - Zmień `downloadUrl` na URL nowego release
   - Dodaj changelog
   - Commit i push do GitHub

### Opcja 2: Własny serwer

1. **Hostuj `version.json`** na swoim serwerze (np. Apache, Nginx)
2. **Zaktualizuj URL** w `UpdateChecker.java`
3. **Przy każdej aktualizacji**:
   - Zbuduj nowy JAR
   - Upload na serwer
   - Zaktualizuj `version.json`

### Opcja 3: Dropbox/Google Drive (dla testów)

1. Upload `version.json` do Dropbox/Drive
2. Wygeneruj **publiczny link**
3. Użyj tego linku w `UpdateChecker.java`

## 🔢 Wersjonowanie

Format: `MAJOR.MINOR.PATCH` (np. `1.0.1`)

- **MAJOR** - duże zmiany, breaking changes
- **MINOR** - nowe funkcje, kompatybilne wstecz
- **PATCH** - bugfixy, małe poprawki

Przykłady:
- `1.0.0` → `1.0.1` - bugfix
- `1.0.1` → `1.1.0` - nowa funkcja
- `1.1.0` → `2.0.0` - duża zmiana

## 📝 Changelog

Formatuj changelog czytelnie:

```json
{
  "changelog": "✨ Nowe funkcje:\n- Dodano emotki\n- Nowy HUD Editor\n\n🐛 Poprawki:\n- Naprawiono crash\n- Poprawiono kolory\n\n⚠️ Ważne:\n- Wymaga Java 21"
}
```

Emoji do użycia:
- ✨ Nowe funkcje
- 🐛 Bugfixy
- ⚡ Optymalizacje
- 🎨 UI/UX
- 🔒 Bezpieczeństwo
- ⚠️ Ważne informacje
- 🔥 Breaking changes

## 🚀 Workflow wydania nowej wersji

1. **Zaktualizuj wersję** w `UpdateChecker.java`:
   ```java
   public static final String CURRENT_VERSION = "1.0.2";
   ```

2. **Zbuduj launcher**:
   ```bash
   cd MinecraftClient/launcher
   mvn clean package
   ```

3. **Zbuduj mod** (jeśli zmieniłeś):
   ```bash
   cd MinecraftClient/mod
   ./gradlew build
   ```

4. **Utwórz release na GitHub**:
   - Tag: `v1.0.2`
   - Upload: `OnyxClient.jar`
   - Opisz zmiany

5. **Zaktualizuj `version.json`**:
   ```json
   {
     "version": "1.0.2",
     "downloadUrl": "https://github.com/TWOJ_USERNAME/onyxclient/releases/download/v1.0.2/OnyxClient.jar",
     "changelog": "..."
   }
   ```

6. **Commit i push**:
   ```bash
   git add version.json
   git commit -m "Release v1.0.2"
   git push
   ```

7. **Gotowe!** Użytkownicy zobaczą powiadomienie o aktualizacji

## 🧪 Testowanie

Przed wydaniem:

1. **Zmień wersję** w `version.json` na wyższą
2. **Uruchom launcher** - powinno pokazać powiadomienie
3. **Kliknij "Zaktualizuj"** - sprawdź czy pobiera
4. **Restart** - sprawdź czy nowa wersja działa

## 🔐 Bezpieczeństwo

- ✅ Launcher sprawdza **tylko HTTPS** URL
- ✅ Tworzy **backup** przed aktualizacją
- ✅ Sprawdza aktualizacje **max raz na godzinę** (cache)
- ✅ Użytkownik **musi kliknąć** żeby zaktualizować (nie auto)

## 📊 Statystyki (opcjonalnie)

Możesz dodać tracking ile osób pobiera aktualizacje:

```java
// W UpdateChecker.downloadAndInstall()
// Wyślij request do swojego API:
HttpRequest.newBuilder()
    .uri(URI.create("https://twoj-serwer.com/api/update-stats"))
    .POST(HttpRequest.BodyPublishers.ofString(
        "{\"version\":\"" + version + "\",\"timestamp\":" + System.currentTimeMillis() + "}"
    ))
    .build();
```

## ❓ FAQ

**Q: Czy mogę wyłączyć auto-update?**
A: Tak, usuń wywołanie `UpdateChecker.checkForUpdates()` z `LauncherUI.show()`

**Q: Jak często sprawdza aktualizacje?**
A: Przy każdym uruchomieniu launchera, ale cache na 1h

**Q: Co jeśli pobieranie się nie powiedzie?**
A: Launcher zachowa starą wersję (backup) i pokaże błąd

**Q: Czy mogę hostować na własnym serwerze?**
A: Tak! Zmień tylko `VERSION_CHECK_URL` w `UpdateChecker.java`

**Q: Jak wymusić sprawdzenie aktualizacji?**
A: Użyj `UpdateChecker.forceCheck()` - ignoruje cache

## 🎯 Przykład użycia

```java
// Sprawdź aktualizacje
UpdateChecker.UpdateInfo update = UpdateChecker.checkForUpdates();

if (update != null && update.isNewer) {
    System.out.println("Dostępna wersja: " + update.version);
    System.out.println("Changelog: " + update.changelog);
    
    // Pobierz i zainstaluj
    boolean success = UpdateChecker.downloadAndInstall(
        update.downloadUrl,
        (progress, status) -> {
            System.out.println(status + ": " + (progress * 100) + "%");
        }
    );
    
    if (success) {
        System.out.println("Aktualizacja zakończona! Restart wymagany.");
    }
}
```

## 📞 Support

Jeśli masz problemy:
1. Sprawdź logi w konsoli
2. Sprawdź czy `version.json` jest dostępny (otwórz URL w przeglądarce)
3. Sprawdź czy `downloadUrl` jest poprawny
4. Sprawdź uprawnienia do zapisu plików

---

**Autor:** OnyxClient Team  
**Wersja dokumentacji:** 1.0  
**Data:** 2024
