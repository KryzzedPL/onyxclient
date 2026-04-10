#!/bin/bash

# 🚀 Skrypt do wydawania nowej wersji OnyxClient
# Użycie: ./release.sh 1.0.2 "Opis zmian"

set -e  # Zatrzymaj przy błędzie

# Kolory
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
PURPLE='\033[0;35m'
NC='\033[0m' # No Color

# Funkcje pomocnicze
print_step() {
    echo -e "${BLUE}==>${NC} ${PURPLE}$1${NC}"
}

print_success() {
    echo -e "${GREEN}✓${NC} $1"
}

print_error() {
    echo -e "${RED}✗${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}⚠${NC} $1"
}

# Sprawdź argumenty
if [ $# -lt 1 ]; then
    print_error "Użycie: ./release.sh <wersja> [changelog]"
    echo "Przykład: ./release.sh 1.0.2 \"Naprawiono bugi\""
    exit 1
fi

NEW_VERSION=$1
CHANGELOG=${2:-"Nowa wersja $NEW_VERSION"}

print_step "🚀 Wydawanie OnyxClient v$NEW_VERSION"
echo ""

# Sprawdź czy jesteśmy w głównym katalogu
if [ ! -d "launcher" ] || [ ! -d "mod" ]; then
    print_error "Uruchom skrypt z katalogu MinecraftClient!"
    exit 1
fi

# Sprawdź czy git jest czysty
if [ -n "$(git status --porcelain)" ]; then
    print_warning "Masz niezacommitowane zmiany!"
    read -p "Kontynuować? (y/n) " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        exit 1
    fi
fi

# 1. Zaktualizuj wersję w UpdateChecker.java
print_step "1. Aktualizacja wersji w kodzie..."
UPDATER_FILE="launcher/src/main/java/launcher/UpdateChecker.java"
if [ -f "$UPDATER_FILE" ]; then
    sed -i.bak "s/public static final String CURRENT_VERSION = \".*\";/public static final String CURRENT_VERSION = \"$NEW_VERSION\";/" "$UPDATER_FILE"
    rm "${UPDATER_FILE}.bak" 2>/dev/null || true
    print_success "Zaktualizowano UpdateChecker.java"
else
    print_error "Nie znaleziono $UPDATER_FILE"
    exit 1
fi

# 2. Zbuduj mod
print_step "2. Budowanie moda..."
cd mod
if [ -f "gradlew" ]; then
    chmod +x gradlew
    ./gradlew clean build
    print_success "Mod zbudowany"
else
    print_error "Nie znaleziono gradlew"
    exit 1
fi
cd ..

# 3. Zbuduj launcher
print_step "3. Budowanie launchera..."
cd launcher
if [ -f "mvnw" ]; then
    chmod +x mvnw
    ./mvnw clean package
    print_success "Launcher zbudowany"
elif command -v mvn &> /dev/null; then
    mvn clean package
    print_success "Launcher zbudowany"
else
    print_error "Nie znaleziono Maven (mvn lub mvnw)"
    exit 1
fi
cd ..

# 4. Skopiuj pliki do katalogu release
print_step "4. Przygotowywanie plików release..."
RELEASE_DIR="release/v$NEW_VERSION"
mkdir -p "$RELEASE_DIR"

# Launcher
if [ -f "launcher/target/launcher-1.0.0.jar" ]; then
    cp "launcher/target/launcher-1.0.0.jar" "$RELEASE_DIR/OnyxClient.jar"
    print_success "Skopiowano launcher → $RELEASE_DIR/OnyxClient.jar"
else
    print_error "Nie znaleziono launcher/target/launcher-1.0.0.jar"
    exit 1
fi

# Mod
MOD_JAR=$(find mod/build/libs -name "*.jar" ! -name "*-sources.jar" ! -name "*-dev.jar" | head -n 1)
if [ -f "$MOD_JAR" ]; then
    cp "$MOD_JAR" "$RELEASE_DIR/onyxclient-mod-$NEW_VERSION.jar"
    print_success "Skopiowano mod → $RELEASE_DIR/onyxclient-mod-$NEW_VERSION.jar"
else
    print_error "Nie znaleziono pliku JAR moda"
    exit 1
fi

# 5. Zaktualizuj version.json
print_step "5. Aktualizacja version.json..."

# Escape newlines w changelog
CHANGELOG_ESCAPED=$(echo "$CHANGELOG" | sed 's/$/\\n/' | tr -d '\n' | sed 's/\\n$//')

cat > version.json << EOF
{
  "version": "$NEW_VERSION",
  "downloadUrl": "https://github.com/KryzzedPL/onyxclient/releases/download/v$NEW_VERSION/OnyxClient.jar",
  "changelog": "$CHANGELOG_ESCAPED"
}
EOF

print_success "Zaktualizowano version.json"

# 6. Podsumowanie
echo ""
print_step "📦 Podsumowanie:"
echo "  Wersja: $NEW_VERSION"
echo "  Pliki:"
echo "    - $RELEASE_DIR/OnyxClient.jar"
echo "    - $RELEASE_DIR/onyxclient-mod-$NEW_VERSION.jar"
echo "  Changelog: $CHANGELOG"
echo ""

# 7. Git commit
print_step "6. Commit zmian do Git..."
git add version.json "$UPDATER_FILE"
git commit -m "Release v$NEW_VERSION" || print_warning "Brak zmian do commit"
print_success "Zmiany zacommitowane"

# 8. Git tag
print_step "7. Tworzenie tagu Git..."
git tag -a "v$NEW_VERSION" -m "Release v$NEW_VERSION: $CHANGELOG"
print_success "Tag v$NEW_VERSION utworzony"

# 9. Instrukcje
echo ""
print_step "✅ Gotowe! Następne kroki:"
echo ""
echo "1. Push zmian do GitHub:"
echo "   ${GREEN}git push origin main${NC}"
echo "   ${GREEN}git push origin v$NEW_VERSION${NC}"
echo ""
echo "2. Utwórz release na GitHub:"
echo "   - Idź do: https://github.com/KryzzedPL/onyxclient/releases/new"
echo "   - Tag: v$NEW_VERSION"
echo "   - Title: OnyxClient v$NEW_VERSION"
echo "   - Description: $CHANGELOG"
echo "   - Upload: $RELEASE_DIR/OnyxClient.jar"
echo "   - Kliknij 'Publish release'"
echo ""
echo "3. Sprawdź czy działa:"
echo "   - Uruchom starą wersję launchera"
echo "   - Powinno pokazać powiadomienie o aktualizacji"
echo "   - Kliknij 'Zaktualizuj teraz'"
echo ""
print_success "Release v$NEW_VERSION przygotowany!"
