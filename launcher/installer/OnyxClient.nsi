; OnyxClient Installer
; Kodowanie: UTF-8 BOM - NIE uzywac polskich znakow bezposrednio

Unicode True

;--------------------------------
Name "OnyxClient"
OutFile "OnyxClient-Setup.exe"
InstallDir "$LOCALAPPDATA\OnyxClient"
InstallDirRegKey HKCU "Software\OnyxClient" "InstallDir"
RequestExecutionLevel user
SetCompressor /SOLID lzma

VIProductVersion "1.0.0.0"
VIAddVersionKey "ProductName"     "OnyxClient"
VIAddVersionKey "ProductVersion"  "1.0.0"
VIAddVersionKey "FileDescription" "OnyxClient Minecraft Launcher"
VIAddVersionKey "LegalCopyright"  "OnyxTeam 2026"

;--------------------------------
!include "MUI2.nsh"

; Logo - lewy panel (sidebar 164x314)
!define MUI_WELCOMEFINISHPAGE_BITMAP   "welcome.bmp"
; Logo - gorny pasek (header 150x57)
!define MUI_HEADERIMAGE
!define MUI_HEADERIMAGE_BITMAP         "header.bmp"
!define MUI_HEADERIMAGE_RIGHT

; Strona powitalna
!define MUI_WELCOMEPAGE_TITLE    "Instalator OnyxClient"
!define MUI_WELCOMEPAGE_TEXT     "Zaraz zainstalujemy OnyxClient na Twoim komputerze.$\r$\n$\r$\nOnyxClient to launcher Minecraft z wbudowanymi modami FPS, edytorem HUD, kosmetykami, emotkami i wieloma innymi funkcjami.$\r$\n$\r$\nZamknij inne aplikacje przed instalacja.$\r$\n$\r$\nKliknij Dalej aby zaczac."

; Strona wyboru folderu
!define MUI_DIRECTORYPAGE_TEXT_TOP "Wybierz folder instalacji OnyxClient."

; Strona konca
!define MUI_FINISHPAGE_TITLE     "Gotowe!"
!define MUI_FINISHPAGE_TEXT      "OnyxClient zostal zainstalowany.$\r$\n$\r$\nSkrot pojawil sie na pulpicie i w menu Start.$\r$\n$\r$\nMilo grac!"
!define MUI_FINISHPAGE_RUN       "$INSTDIR\OnyxClient.exe"
!define MUI_FINISHPAGE_RUN_TEXT  "Uruchom OnyxClient"

; Strony
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH

!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES

; Jezyk MUSI byc po stronach
!insertmacro MUI_LANGUAGE "Polish"

;--------------------------------
Section "OnyxClient" SecMain
    SectionIn RO
    SetOutPath "$INSTDIR"
    SetOverwrite on

    ; Kopiuj pliki
    File /r "OnyxClient\*.*"

    ; Rejestr
    WriteRegStr HKCU "Software\OnyxClient" "InstallDir" "$INSTDIR"
    WriteRegStr HKCU "Software\OnyxClient" "Version"    "1.0.0"

    ; Skrot na pulpicie
    CreateShortcut "$DESKTOP\OnyxClient.lnk" "$INSTDIR\OnyxClient.exe" \
        "" "$INSTDIR\OnyxClient.exe" 0 SW_SHOWNORMAL "" "OnyxClient Minecraft Launcher"

    ; Menu Start
    CreateDirectory "$SMPROGRAMS\OnyxClient"
    CreateShortcut "$SMPROGRAMS\OnyxClient\OnyxClient.lnk" "$INSTDIR\OnyxClient.exe" \
        "" "$INSTDIR\OnyxClient.exe" 0 SW_SHOWNORMAL "" "OnyxClient Minecraft Launcher"
    CreateShortcut "$SMPROGRAMS\OnyxClient\Odinstaluj.lnk" "$INSTDIR\Uninstall.exe"

    ; Dodaj/Usun programy
    WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\OnyxClient" \
        "DisplayName" "OnyxClient"
    WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\OnyxClient" \
        "DisplayVersion" "1.0.0"
    WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\OnyxClient" \
        "Publisher" "OnyxTeam"
    WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\OnyxClient" \
        "UninstallString" "$INSTDIR\Uninstall.exe"
    WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\OnyxClient" \
        "InstallLocation" "$INSTDIR"
    WriteRegDWORD HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\OnyxClient" \
        "NoModify" 1
    WriteRegDWORD HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\OnyxClient" \
        "NoRepair" 1

    WriteUninstaller "$INSTDIR\Uninstall.exe"
SectionEnd

;--------------------------------
Section "Uninstall"
    ; Usun folder instalacji (launcher + Java runtime)
    RMDir /r "$INSTDIR"

    ; Usun skrot z pulpitu
    Delete "$DESKTOP\OnyxClient.lnk"

    ; Usun folder w menu Start
    RMDir /r "$SMPROGRAMS\OnyxClient"

    ; Usun dane klienta z profilu uzytkownika (pliki gry, konfiguracja)
    RMDir /r "$PROFILE\.onyxclient"

    ; Usun wpisy rejestru
    DeleteRegKey HKCU "Software\OnyxClient"
    DeleteRegKey HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\OnyxClient"

    ; Komunikat po odinstalowaniu
    MessageBox MB_OK "OnyxClient zostal odinstalowany.$\r$\nDzieki za korzystanie!"
SectionEnd
