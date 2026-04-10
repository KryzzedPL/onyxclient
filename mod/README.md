# OnyxClient Mod - Instalacja

## Wymagania
- Java 21+
- Fabric Loader 0.15.11
- Minecraft 1.21.1

## Budowanie
```bash
cd MinecraftClient/mod
gradle build
```
Plik JAR znajdziesz w `build/libs/onyxclient-1.0.0.jar`

## Instalacja
1. Zainstaluj Fabric Loader dla MC 1.21.1: https://fabricmc.net/use/installer/
2. Skopiuj `onyxclient-1.0.0.jar` do folderu `.minecraft/mods/`
3. Uruchom Minecraft przez launcher OnyxClient

## Sterowanie
- **Right Shift** - otwiera HUD Editor (przeciągaj elementy)
- **Środkowy przycisk w HUD Editor** - otwiera ONYX Settings
- **ESC** - zamknij edytor/ustawienia

## Funkcje
### HUD Elements
- FPS Counter (kolorowy: zielony/żółty/czerwony)
- Ping/Latency (kolorowy)
- Koordinaty XYZ
- Zbroja
- Prędkość (bloki/s)
- Kierunek świata
- CPS Counter
- Zegar

### Render
- Fullbright, No Fog, Zoom, Freelook
- Hitboxy, Nametagi, Chams, ESP, Tracery
- Fast Place

### Misc
- Rainbow Mode (wszystkie elementy tęczowe)
- Auto Sprint, No Hurt Camera
- Time/Weather Changer (klient)
