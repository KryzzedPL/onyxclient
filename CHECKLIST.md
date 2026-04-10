# ✅ Checklist - Co zrobić teraz?

## 📝 Szybka lista zadań:

### ✅ Już zrobione (nie musisz tego robić):
- [x] System auto-update jest gotowy
- [x] Twój GitHub username (`KryzzedPL`) jest ustawiony we wszystkich plikach
- [x] Wszystkie funkcje są naprawione (Zoom, Freelook, No Hurt Camera, etc.)
- [x] HUD Editor i emotki są ulepszone
- [x] Skrypty do wydawania wersji są gotowe

### 🔲 Co musisz zrobić (krok po kroku):

#### 1. Załóż repozytorium GitHub
- [ ] Idź na https://github.com
- [ ] Zaloguj się jako `KryzzedPL`
- [ ] Kliknij "+" → "New repository"
- [ ] Nazwa: `onyxclient` (dokładnie tak!)
- [ ] Public ✅
- [ ] Add README ✅
- [ ] Create repository

#### 2. Zainstaluj Git (jeśli nie masz)
- [ ] Pobierz z: https://git-scm.com/downloads
- [ ] Zainstaluj
- [ ] Restart PowerShell

#### 3. Upload kodu do GitHub
Otwórz PowerShell w folderze `MinecraftClient`:
```powershell
git init
git add .
git commit -m "Initial commit - OnyxClient v1.0.1"
git branch -M main
git remote add origin https://github.com/KryzzedPL/onyxclient.git
git push -u origin main
```

**Jeśli poprosi o login:**
- [ ] Wygeneruj Personal Access Token (GitHub → Settings → Developer settings → Personal access tokens)
- [ ] Użyj tokena jako hasła

#### 4. Włącz GitHub Pages
- [ ] W repo na GitHub: Settings → Pages
- [ ] Source: main branch, / (root)
- [ ] Save
- [ ] Poczekaj 2-3 minuty

#### 5. Sprawdź czy działa
- [ ] Otwórz: https://KryzzedPL.github.io/onyxclient/version.json
- [ ] Powinien pokazać JSON z wersją 1.0.1

#### 6. Zbuduj pierwszą wersję
W PowerShell w folderze `MinecraftClient`:
```powershell
.\release.bat 1.0.1 "Pierwsza wersja OnyxClient"
```

#### 7. Push zmian
```powershell
git push origin main
git push origin v1.0.1
```

#### 8. Utwórz release na GitHub
- [ ] Idź na: https://github.com/KryzzedPL/onyxclient/releases/new
- [ ] Tag: v1.0.1
- [ ] Title: OnyxClient v1.0.1
- [ ] Upload: `release/v1.0.1/OnyxClient.jar`
- [ ] Publish release

#### 9. Testuj!
- [ ] Uruchom `OnyxClient.jar`
- [ ] Poczekaj 5 sekund
- [ ] Powinno pokazać powiadomienie o aktualizacji
- [ ] Kliknij "Zaktualizuj teraz"
- [ ] Sprawdź czy działa

## 🎯 Gotowe!

Teraz możesz dawać swojego clienta innym ludziom!

Gdy zrobisz zmiany w kodzie:
1. `git add .`
2. `git commit -m "Opis zmian"`
3. `.\release.bat 1.0.2 "Opis zmian"`
4. `git push origin main && git push origin v1.0.2`
5. Utwórz release na GitHub

Użytkownicy automatycznie zobaczą powiadomienie! 🎉

## 📚 Potrzebujesz więcej informacji?

- **Szybki start:** `JAK_ZACZAC.md`
- **Szczegółowy przewodnik:** `SETUP_GITHUB.md`
- **Jak działa auto-update:** `UPDATE_SYSTEM.md`
- **Podsumowanie zmian:** `PODSUMOWANIE.md`

---

**Powodzenia!** 🚀
