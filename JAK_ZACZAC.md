# 🚀 Jak zacząć z systemem auto-update

## ✅ Co już jest zrobione:

1. ✅ System auto-update jest gotowy
2. ✅ Twój GitHub username (`KryzzedPL`) jest już ustawiony we wszystkich plikach
3. ✅ Launcher będzie sprawdzał aktualizacje przy starcie

## 📋 Co musisz teraz zrobić:

### Krok 1: Załóż repozytorium GitHub

1. Idź na https://github.com (zaloguj się jako `KryzzedPL`)
2. Kliknij **"+"** w prawym górnym rogu → **"New repository"**
3. Wypełnij:
   - **Repository name:** `onyxclient` (dokładnie tak!)
   - **Description:** "OnyxClient - Minecraft PVP Client"
   - **Public** ✅ (musi być publiczne!)
   - **Add a README file** ✅
4. Kliknij **"Create repository"**

### Krok 2: Upload kodu do GitHub

Otwórz PowerShell w folderze `MinecraftClient` i wpisz:

```powershell
# Inicjalizuj Git
git init

# Dodaj wszystkie pliki
git add .

# Pierwszy commit
git commit -m "Initial commit - OnyxClient v1.0.1"

# Zmień branch na main
git branch -M main

# Dodaj remote
git remote add origin https://github.com/KryzzedPL/onyxclient.git

# Push do GitHub
git push -u origin main
```

**Jeśli poprosi o login:**
- Username: `KryzzedPL`
- Password: **Personal Access Token** (nie zwykłe hasło!)

#### Jak wygenerować Personal Access Token:

1. GitHub → Settings (Twój profil) → Developer settings
2. Personal access tokens → Tokens (classic)
3. Generate new token (classic)
4. Zaznacz: `repo` (wszystkie opcje)
5. Generate token
6. **SKOPIUJ TOKEN** (nie zobaczysz go ponownie!)
7. Użyj jako hasła przy `git push`

### Krok 3: Włącz GitHub Pages

1. W swoim repo na GitHub, kliknij **"Settings"**
2. W menu po lewej, znajdź **"Pages"**
3. W sekcji **"Source"**:
   - Branch: wybierz **"main"**
   - Folder: wybierz **"/ (root)"**
4. Kliknij **"Save"**
5. Poczekaj 2-3 minuty
6. Odśwież stronę
7. Zobaczysz zielony box z URL:
   ```
   Your site is live at https://KryzzedPL.github.io/onyxclient/
   ```

### Krok 4: Sprawdź czy działa

Otwórz w przeglądarce:
```
https://KryzzedPL.github.io/onyxclient/version.json
```

Powinien pokazać:
```json
{
  "version": "1.0.1",
  "downloadUrl": "https://github.com/KryzzedPL/onyxclient/releases/download/v1.0.1/OnyxClient.jar",
  "changelog": "..."
}
```

✅ Jeśli widzisz JSON - działa!
❌ Jeśli 404 - poczekaj 2-3 minuty i odśwież

### Krok 5: Zbuduj i wydaj pierwszą wersję

W PowerShell w folderze `MinecraftClient`:

```powershell
.\release.bat 1.0.1 "Pierwsza wersja OnyxClient"
```

Skrypt automatycznie:
1. Zbuduje launcher i mod
2. Skopiuje do `release/v1.0.1/`
3. Zaktualizuje `version.json`
4. Zrobi commit i tag

### Krok 6: Push zmian

```powershell
git push origin main
git push origin v1.0.1
```

### Krok 7: Utwórz release na GitHub

1. Idź na: https://github.com/KryzzedPL/onyxclient/releases/new

2. Wypełnij:
   - **Choose a tag:** wybierz `v1.0.1`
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
     ```

3. **Attach binaries:**
   - Kliknij "Attach binaries by dropping them here or selecting them"
   - Upload: `release/v1.0.1/OnyxClient.jar`

4. Kliknij **"Publish release"**

### Krok 8: Testuj!

1. Uruchom `OnyxClient.jar`
2. Poczekaj 5 sekund
3. Powinno pokazać powiadomienie: **"Dostępna aktualizacja!"**
4. Kliknij **"Zaktualizuj teraz"**
5. ✅ Działa!

## 🎯 Następne aktualizacje

Gdy zrobisz zmiany w kodzie:

```powershell
# 1. Commit zmian
git add .
git commit -m "Naprawiono bug X"

# 2. Wydaj nową wersję
.\release.bat 1.0.2 "Naprawiono bug X"

# 3. Push
git push origin main
git push origin v1.0.2

# 4. Utwórz release na GitHub i upload OnyxClient.jar
```

Użytkownicy automatycznie zobaczą powiadomienie! 🎉

## ❓ Problemy?

### "git: command not found"
Zainstaluj Git: https://git-scm.com/downloads

### "404 Not Found" na GitHub Pages
- Poczekaj 2-3 minuty
- Sprawdź czy repo jest **Public**
- Sprawdź czy GitHub Pages jest włączone w Settings

### Potrzebujesz pomocy?
Przeczytaj szczegółowy przewodnik: `SETUP_GITHUB.md`

---

**Powodzenia!** 🚀
