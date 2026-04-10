@echo off
REM 🚀 Skrypt do wydawania nowej wersji OnyxClient (Windows)
REM Użycie: release.bat 1.0.2 "Opis zmian"

setlocal enabledelayedexpansion

if "%~1"=="" (
    echo [ERROR] Użycie: release.bat ^<wersja^> [changelog]
    echo Przykład: release.bat 1.0.2 "Naprawiono bugi"
    exit /b 1
)

set NEW_VERSION=%~1
set CHANGELOG=%~2
if "%CHANGELOG%"=="" set CHANGELOG=Nowa wersja %NEW_VERSION%

echo.
echo ========================================
echo 🚀 Wydawanie OnyxClient v%NEW_VERSION%
echo ========================================
echo.

REM Sprawdź czy jesteśmy w głównym katalogu
if not exist "launcher" (
    echo [ERROR] Uruchom skrypt z katalogu MinecraftClient!
    exit /b 1
)
if not exist "mod" (
    echo [ERROR] Uruchom skrypt z katalogu MinecraftClient!
    exit /b 1
)

REM 1. Zaktualizuj wersję w UpdateChecker.java
echo [1/7] Aktualizacja wersji w kodzie...
set UPDATER_FILE=launcher\src\main\java\launcher\UpdateChecker.java
if exist "%UPDATER_FILE%" (
    powershell -Command "(Get-Content '%UPDATER_FILE%') -replace 'public static final String CURRENT_VERSION = \".*\";', 'public static final String CURRENT_VERSION = \"%NEW_VERSION%\";' | Set-Content '%UPDATER_FILE%'"
    echo [OK] Zaktualizowano UpdateChecker.java
) else (
    echo [ERROR] Nie znaleziono %UPDATER_FILE%
    exit /b 1
)

REM 2. Zbuduj mod
echo.
echo [2/7] Budowanie moda...
cd mod
if exist "gradlew.bat" (
    call gradlew.bat clean build
    if errorlevel 1 (
        echo [ERROR] Błąd budowania moda
        cd ..
        exit /b 1
    )
    echo [OK] Mod zbudowany
) else (
    echo [ERROR] Nie znaleziono gradlew.bat
    cd ..
    exit /b 1
)
cd ..

REM 3. Zbuduj launcher
echo.
echo [3/7] Budowanie launchera...
cd launcher
if exist "mvnw.cmd" (
    call mvnw.cmd clean package
    if errorlevel 1 (
        echo [ERROR] Błąd budowania launchera
        cd ..
        exit /b 1
    )
    echo [OK] Launcher zbudowany
) else (
    where mvn >nul 2>nul
    if errorlevel 1 (
        echo [ERROR] Nie znaleziono Maven (mvn lub mvnw.cmd)
        cd ..
        exit /b 1
    )
    call mvn clean package
    if errorlevel 1 (
        echo [ERROR] Błąd budowania launchera
        cd ..
        exit /b 1
    )
    echo [OK] Launcher zbudowany
)
cd ..

REM 4. Skopiuj pliki do katalogu release
echo.
echo [4/7] Przygotowywanie plików release...
set RELEASE_DIR=release\v%NEW_VERSION%
if not exist "%RELEASE_DIR%" mkdir "%RELEASE_DIR%"

REM Launcher
if exist "launcher\target\launcher-1.0.0.jar" (
    copy /Y "launcher\target\launcher-1.0.0.jar" "%RELEASE_DIR%\OnyxClient.jar" >nul
    echo [OK] Skopiowano launcher
) else (
    echo [ERROR] Nie znaleziono launcher\target\launcher-1.0.0.jar
    exit /b 1
)

REM Mod
for %%f in (mod\build\libs\*.jar) do (
    set MOD_JAR=%%f
    if not "!MOD_JAR:sources=!"=="!MOD_JAR!" set MOD_JAR=
    if not "!MOD_JAR:dev=!"=="!MOD_JAR!" set MOD_JAR=
    if not "!MOD_JAR!"=="" (
        copy /Y "!MOD_JAR!" "%RELEASE_DIR%\onyxclient-mod-%NEW_VERSION%.jar" >nul
        echo [OK] Skopiowano mod
        goto :mod_copied
    )
)
echo [ERROR] Nie znaleziono pliku JAR moda
exit /b 1
:mod_copied

REM 5. Zaktualizuj version.json
echo.
echo [5/7] Aktualizacja version.json...

REM Escape newlines w changelog
set CHANGELOG_ESCAPED=%CHANGELOG:\n=\\n%

(
echo {
echo   "version": "%NEW_VERSION%",
echo   "downloadUrl": "https://github.com/KryzzedPL/onyxclient/releases/download/v%NEW_VERSION%/OnyxClient.jar",
echo   "changelog": "%CHANGELOG_ESCAPED%"
echo }
) > version.json

echo [OK] Zaktualizowano version.json

REM 6. Git commit
echo.
echo [6/7] Commit zmian do Git...
git add version.json "%UPDATER_FILE%" 2>nul
git commit -m "Release v%NEW_VERSION%" 2>nul
if errorlevel 1 (
    echo [WARN] Brak zmian do commit
) else (
    echo [OK] Zmiany zacommitowane
)

REM 7. Git tag
echo.
echo [7/7] Tworzenie tagu Git...
git tag -a "v%NEW_VERSION%" -m "Release v%NEW_VERSION%: %CHANGELOG%" 2>nul
if errorlevel 1 (
    echo [WARN] Tag już istnieje lub błąd
) else (
    echo [OK] Tag v%NEW_VERSION% utworzony
)

REM Podsumowanie
echo.
echo ========================================
echo ✅ Gotowe! Następne kroki:
echo ========================================
echo.
echo 1. Push zmian do GitHub:
echo    git push origin main
echo    git push origin v%NEW_VERSION%
echo.
echo 2. Utwórz release na GitHub:
echo    - Idź do: https://github.com/KryzzedPL/onyxclient/releases/new
echo    - Tag: v%NEW_VERSION%
echo    - Title: OnyxClient v%NEW_VERSION%
echo    - Description: %CHANGELOG%
echo    - Upload: %RELEASE_DIR%\OnyxClient.jar
echo    - Kliknij 'Publish release'
echo.
echo 3. Sprawdź czy działa:
echo    - Uruchom starą wersję launchera
echo    - Powinno pokazać powiadomienie o aktualizacji
echo.
echo Pliki release:
echo    - %RELEASE_DIR%\OnyxClient.jar
echo    - %RELEASE_DIR%\onyxclient-mod-%NEW_VERSION%.jar
echo.
echo ========================================

endlocal
