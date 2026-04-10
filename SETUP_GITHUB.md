# 🚀 Przewodnik: Konfiguracja GitHub dla OnyxClient

## Krok 1: Załóż konto GitHub (jeśli nie masz)

1. Idź na https://github.com
2. Kliknij **"Sign up"**
3. Wybierz **username** (np. `OnyxDev`, `MinecraftPL`)
   - To będzie Twój `TWOJ_USERNAME`!
   - Zapamiętaj go!
4. Podaj email i hasło
5. Zweryfikuj email

## Krok 2: Utwórz repozytorium

1. Zaloguj się na GitHub
2. Kliknij **"+"** w prawym górnym rogu
3. Wybierz **"New repository"**
4. Wypełnij:
   - **Repository name:** `onyxclient`
   - **Description:** "OnyxClient - Minecraft PVP Client"
   - **Public** ✅ (musi być publiczne!)
   - **Add a README file** ✅
5. Kliknij **"Create repository"**

## Krok 3: Upload kodu do GitHub

Otwórz terminal/PowerShell w folderze `MinecraftClient`:

```bash
# Inicjalizuj Git
git init

# Dodaj wszystkie pliki
git add .

# Pierwszy commit
git commit -m "Initial commit - OnyxClient v1.0.0"

# Zmień branch na main
git branch -M main

# Dodaj remote (ZMIEŃ OnyxDev na swój username!)
git remote add origin https://github.com/OnyxDev/onyxclient.git

# Push do GitHub
git push -u origin main
```

**⚠️ WAŻNE:** Zmień `OnyxDev` na swój username GitHub!

Jeśli poprosi o login:
- Username: twój username GitHub
- Password: **Personal Access Token** (nie hasło!)

### Jak wygenerować Personal Access Token:

1. GitHub → Settings (Twój profil) → Developer settings
2. Personal access tokens → Tokens (classic)
3. Generate new token (classic)
4. Zaznacz: `repo` (wszystkie opcje)
5. Generate token
6. **SKOPIUJ TOKEN** (nie zobaczysz go ponownie!)
7. Użyj jako hasła przy `git push`

## Krok 4: Włącz GitHub Pages

1. W swoim repo na GitHub, kliknij **"Settings"**
2. W menu po lewej, znajdź **"Pages"**
3. W sekcji **"Source"**:
   - Branch: wybierz **"main"**
   - Folder: wybierz **"/ (root)"**
4. Kliknij **"Save"**
5. Poczekaj 1-2 minuty
6. Odśwież stronę
7. Zobaczysz zielony box z URL:
   ```
   Your site is live at https://OnyxDev.github.io/onyxclient/
   ```

## Krok 5: Zaktualizuj kod z Twoim username

### A. UpdateChecker.java

Otwórz: `launcher/src/main/java/launcher/UpdateChecker.java`

Znajdź linię:
```java
private static final String VERSION_CHECK_URL = "https://TWOJ_USERNAME.github.io/onyxclient/version.json";
```

Zmień `TWOJ_USERNAME` na swój username, np:
```java
private static final String VERSION_CHECK_URL = "https://OnyxDev.github.io/onyxclient/version.json";
```

### B. version.json

Otwórz: `version.json`

Znajdź:
```json
"downloadUrl": "https://github.com/TWOJ_USERNAME/onyxclient/releases/download/v1.0.1/OnyxClient.jar"
```

Zmień `TWOJ_USERNAME` na swój username, np:
```json
"downloadUrl": "https://github.com/OnyxDev/onyxclient/releases/download/v1.0.1/OnyxClient.jar"
```

### C. Skrypty release

**release.sh** (Linux/Mac) - linia 60:
```bash
"downloadUrl": "https://github.com/TWOJ_USERNAME/onyxclient/releases/download/v$NEW_VERSION/OnyxClient.jar",
```
Zmień na:
```bash
"downloadUrl": "https://github.com/OnyxDev/onyxclient/releases/download/v$NEW_VERSION/OnyxClient.jar",
```

**release.bat** (Windows) - linia 95:
```batch
echo   "downloadUrl": "https://github.com/TWOJ_USERNAME/onyxclient/releases/download/v%NEW_VERSION%/OnyxClient.jar",
```
Zmień na:
```batch
echo   "downloadUrl": "https://github.com/OnyxDev/onyxclient/releases/download/v%NEW_VERSION%/OnyxClient.jar",
```

## Krok 6: Commit i push zmian

```bash
git add .
git commit -m "Update GitHub username"
git push
```

## Krok 7: Sprawdź czy działa

Otwórz w przeglądarce (zmień OnyxDev na swój username):
```
https://OnyxDev.github.io/onyxclient/version.json
```

Powinien pokazać:
```json
{
  "version": "1.0.1",
  "downloadUrl": "https://github.com/OnyxDev/onyxclient/releases/download/v1.0.1/OnyxClient.jar",
  "changelog": "..."
}
```

✅ Jeśli widzisz JSON - działa!
❌ Jeśli 404 - poczekaj 2-3 minuty i odśwież

## Krok 8: Zbuduj i wydaj pierwszą wersję

### Windows:
```batch
cd MinecraftClient
release.bat 1.0.1 "Pierwsza wersja OnyxClient"
```

### Linux/Mac:
```bash
cd MinecraftClient
chmod +x release.sh
./release.sh 1.0.1 "Pierwsza wersja OnyxClient"
```

Skrypt:
1. Zbuduje launcher i mod
2. Skopiuje do `release/v1.0.1/`
3. Zaktualizuje `version.json`
4. Zrobi commit i tag

## Krok 9: Utwórz release na GitHub

1. Push zmian:
   ```bash
   git push origin main
   git push origin v1.0.1
   ```

2. Idź na GitHub do swojego repo

3. Kliknij **"Releases"** (po prawej stronie)

4. Kliknij **"Create a new release"**

5. Wypełnij:
   - **Choose a tag:** wybierz `v1.0.1` (lub wpisz jeśli nie ma)
   - **Release title:** `OnyxClient v1.0.1`
   - **Description:**
     ```
     ## 🎮 OnyxClient v1.0.1
     
     Pierwsza publiczna wersja!
     
     ### ✨ Funkcje:
     - HUD Editor (Right Shift)
     - Emotki (B)
     - Zoom (C)
     - Freelook (V)
     - No Hurt Camera
     - No Fog
     - Fast Place
     - Fullbright
     - I wiele więcej!
     
     ### 📥 Instalacja:
     1. Pobierz `OnyxClient.jar`
     2. Uruchom
     3. Zaloguj się
     4. Wybierz wersję Minecraft
     5. Kliknij GRAJ!
     ```

6. **Attach binaries:**
   - Kliknij "Attach binaries by dropping them here or selecting them"
   - Upload: `release/v1.0.1/OnyxClient.jar`

7. Kliknij **"Publish release"**

## Krok 10: Testuj auto-update

1. Uruchom `OnyxClient.jar` (wersja 1.0.0)
2. Poczekaj 5 sekund
3. Powinno pokazać powiadomienie: **"Dostępna aktualizacja!"**
4. Kliknij **"Zaktualizuj teraz"**
5. Poczekaj na pobieranie
6. Kliknij **"Uruchom ponownie"**
7. ✅ Launcher uruchomi się w wersji 1.0.1!

## 🎯 Następne wydania

Gdy zrobisz zmiany w kodzie:

```bash
# 1. Commit zmian
git add .
git commit -m "Naprawiono bug X"

# 2. Wydaj nową wersję
./release.sh 1.0.2 "Naprawiono bug X"

# 3. Push
git push origin main
git push origin v1.0.2

# 4. Utwórz release na GitHub i upload OnyxClient.jar
```

Użytkownicy automatycznie zobaczą powiadomienie! 🎉

## ❓ Problemy?

### "git: command not found"
Zainstaluj Git: https://git-scm.com/downloads

### "Permission denied (publickey)"
Użyj HTTPS zamiast SSH:
```bash
git remote set-url origin https://github.com/OnyxDev/onyxclient.git
```

### "404 Not Found" na GitHub Pages
- Poczekaj 2-3 minuty
- Sprawdź czy repo jest **Public**
- Sprawdź czy GitHub Pages jest włączone w Settings

### "Failed to download update"
- Sprawdź czy URL w `version.json` jest poprawny
- Sprawdź czy release istnieje na GitHub
- Sprawdź czy plik nazywa się dokładnie `OnyxClient.jar`

## 📞 Potrzebujesz pomocy?

1. Sprawdź czy wszystkie URL mają Twój username (nie `TWOJ_USERNAME`)
2. Sprawdź czy GitHub Pages działa (otwórz URL w przeglądarce)
3. Sprawdź czy release istnieje na GitHub
4. Sprawdź logi w konsoli launchera

---

**Powodzenia!** 🚀
