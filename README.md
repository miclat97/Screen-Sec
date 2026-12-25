# ScreenSec

Prosta aplikacja na Androida (Kotlin + Jetpack Compose), która wyświetla niewidoczną na co dzień pełnoekranową nakładkę z flagą `FLAG_SECURE`. Dzięki temu zrzuty ekranu, nagrywanie ekranu oraz przechwytywanie ekranu przez ADB (`screencap`, `screenrecord`, `scrcpy`) rejestrują czarny obraz tam, gdzie Android pozwala na rysowanie nakładek.

## Funkcje

- **Niewidoczna nakładka `FLAG_SECURE`**: pełnoekranowe okno typu `TYPE_APPLICATION_OVERLAY` z minimalną niezerową przezroczystością (`alpha = 0.01f`, ograniczoną przez `InputManager.maximumObscuringOpacityForTouch` na Androidzie 12+), dzięki czemu nie blokuje dotyku w większości aplikacji, pozostaje niewidoczne dla użytkownika i aktywnie wymusza czarną warstwę w SurfaceFlinger.
- **Kafelek Szybkich ustawień (Quick Tile)**: kafelek **„Blokada ekranu”** w panelu powiadomień pozwala natychmiast włączać i wyłączać ochronę. Na Androidzie 13+ możesz go dodać jednym kliknięciem z poziomu aplikacji.
- **Lista wyjątków dla wybranych aplikacji**: wyszukiwanie, filtrowanie (tylko wykluczone / aplikacje systemowe) oraz przypinanie wykluczonych aplikacji na górze listy. Usługa `AccessibilityService` wykrywa nazwę aktywnego pakietu i natychmiast ukrywa nakładkę dla aplikacji dodanych do wyjątków.
- **Prywatność**: brak uprawnienia `INTERNET`, a konfiguracja `AccessibilityService` ma ustawione `android:canRetrieveWindowContent="false"` (aplikacja nie odczytuje zawartości ekranu).
- **Wznawianie po restarcie**: opcjonalne automatyczne uruchomienie ochrony po ponownym uruchomieniu telefonu.

## Wymagane uprawnienia

1. **Wyświetlanie nad innymi aplikacjami (`SYSTEM_ALERT_WINDOW`)** — wymagane do wyświetlenia nakładki `FLAG_SECURE`.
2. **Ułatwienia dostępu (`AppTrackerAccessibilityService`)** — opcjonalne, wymagane tylko do automatycznego wstrzymywania nakładki dla aplikacji z listy wyjątków.
3. **Powiadomienia (`POST_NOTIFICATIONS`)** — na Androidzie 13+ pozwala wyświetlać ciche powiadomienie usługi w tle z przyciskiem „Wyłącz”.

> **Uwaga o ekranach systemowych:** Android domyślnie ukrywa nakładki innych aplikacji na ekranach Ustawień i podobnych oknach systemowych, chyba że w *Opcjach programistycznych* włączysz przełącznik *Zezwalaj na nakładki ekranowe w Ustawieniach*.

---

## Jak pobrać i zbudować bez Android Studio (minimum miejsca)

**Nie musisz instalować Android Studio**, emulatorów ani NDK. Gotowe pliki `.apk` znajdziesz też w zakładce [GitHub Releases](https://github.com/miclat97/Screen-Sec/releases). Jeśli wolisz skompilować samodzielnie, na Linuxie i Windowsie wystarczy minimalny zestaw z terminala:

| Składnik | Szacowane miejsce |
|---|---|
| JDK 21 (lub 17) | ~200–300 MB |
| Android Command Line Tools + tylko `platforms;android-35` i `build-tools;35.0.0` (opcjonalnie `platform-tools` dla `adb`) | ~400–500 MB (zamiast kilkunastu GB Android Studio) |
| Cache Gradle (pobierany przy pierwszym buildzie) | ~300 MB |

> Jeśli poniższe bezpośrednie linki do `commandlinetools-*.zip` w przyszłości przestaną być aktualne, najnowsze znajdziesz na oficjalnej stronie Google w sekcji **Command line tools only**: <https://developer.android.com/studio#command-line-tools-only>

---

### Linux (krok po kroku, bash)

Tak, na Linuxie Android SDK działa natywnie i jest nawet wygodniejsze niż na Windowsie.

#### 1. Zainstaluj Git, `curl`, `unzip` i OpenJDK 21 (lub 17)

Ubuntu / Debian (np. Debian 13 Trixie, gdzie `openjdk-17-jdk` został zastąpiony przez OpenJDK 21):
```bash
sudo apt update && sudo apt install -y git curl unzip openjdk-21-jdk
```
*(Alternatywnie `default-jdk`, które działa na Debianie 12/13 i Ubuntu. Fedora: `sudo dnf install -y git curl unzip java-21-openjdk-devel`, Arch: `sudo pacman -S --needed git curl unzip jdk21-openjdk`.)*

#### 2. Sklonuj repozytorium

```bash
git clone https://github.com/miclat97/Screen-Sec.git
cd Screen-Sec
```

#### 3. Pobierz minimalne Android Command Line Tools

```bash
export ANDROID_HOME="$HOME/android-sdk"
mkdir -p "$ANDROID_HOME/cmdline-tools"
curl -L https://dl.google.com/android/repository/commandlinetools-linux-15859902_latest.zip -o /tmp/cmdline-tools.zip
unzip -q /tmp/cmdline-tools.zip -d /tmp/cmdline-unpack
mv /tmp/cmdline-unpack/cmdline-tools "$ANDROID_HOME/cmdline-tools/latest"
rm -rf /tmp/cmdline-tools.zip /tmp/cmdline-unpack
```

*(Jeśli zamkniesz terminal i wrócisz później, ustaw ponownie `export ANDROID_HOME="$HOME/android-sdk"` albo dopisz tę linię do `~/.bashrc`.)*

#### 4. Zaakceptuj licencje i zainstaluj tylko wymagane paczki SDK

```bash
yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platforms;android-35" "build-tools;35.0.0"
```

*(Opcjonalnie, jeśli chcesz instalować APK przez USB za pomocą `adb`, dopisz na końcu `"platform-tools"`.)*

#### 5. Zbuduj plik APK

```bash
chmod +x ./gradlew
./gradlew assembleDebug
```

*(Jeśli chcesz przy okazji uruchomić testy jednostkowe: `./gradlew testDebugUnitTest assembleDebug`.)*

Gotowy plik APK znajdziesz w:
```text
app/build/outputs/apk/debug/app-debug.apk
```

---

### Windows (krok po kroku, PowerShell)

#### 1. Zainstaluj Git i JDK 21 (lub 17)

```powershell
winget install --id Git.Git -e
winget install --id EclipseAdoptium.Temurin.21.JDK -e
```

**Ważne:** po instalacji zamknij i otwórz nowe okno PowerShell, aby odświeżył się `PATH`.

#### 2. Sklonuj repozytorium

```powershell
git clone https://github.com/miclat97/Screen-Sec.git
cd Screen-Sec
```

#### 3. Pobierz minimalne Android Command Line Tools

```powershell
$env:ANDROID_HOME = "C:\android-sdk"
New-Item -ItemType Directory -Force -Path "$env:ANDROID_HOME\cmdline-tools" | Out-Null
Invoke-WebRequest -Uri "https://dl.google.com/android/repository/commandlinetools-win-15859902_latest.zip" -OutFile "$env:TEMP\cmdline-tools.zip"
Expand-Archive -Path "$env:TEMP\cmdline-tools.zip" -DestinationPath "$env:TEMP\cmdline-unpack" -Force
Move-Item -Path "$env:TEMP\cmdline-unpack\cmdline-tools" -Destination "$env:ANDROID_HOME\cmdline-tools\latest"
Remove-Item -Recurse -Force "$env:TEMP\cmdline-tools.zip", "$env:TEMP\cmdline-unpack"
```

*(Zmienna `$env:ANDROID_HOME` działa w bieżącym oknie PowerShell. Jeśli otworzysz nowe okno później, wpisz ponownie `$env:ANDROID_HOME = "C:\android-sdk"`.)*

#### 4. Zaakceptuj licencje i zainstaluj tylko wymagane paczki SDK

```powershell
1..20 | ForEach-Object { "y" } | & "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" --licenses
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" "platforms;android-35" "build-tools;35.0.0"
```

*(Opcjonalnie dodaj `"platform-tools"`, jeśli chcesz używać `adb`.)*

#### 5. Zbuduj plik APK

```powershell
.\gradlew.bat assembleDebug
```

*(Z testami jednostkowymi: `.\gradlew.bat testDebugUnitTest assembleDebug`.)*

Gotowy plik APK znajdziesz w:
```text
app\build\outputs\apk\debug\app-debug.apk
```

---

## Instalacja APK na telefonie

- **Najprościej (bez `adb`)**: skopiuj `app-debug.apk` na telefon (kabel USB / chmura / lokalne udostępnianie), otwórz go w menedżerze plików i zainstaluj (Android poprosi o zgodę na instalację z nieznanych źródeł).
- **Przez `adb`**: jeśli doinstalowałeś paczkę `platform-tools`, podłącz telefon z włączonym debugowaniem USB i uruchom:
  - Linux: `"$ANDROID_HOME/platform-tools/adb" install -r app/build/outputs/apk/debug/app-debug.apk`
  - Windows: `& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk`

### Pierwsze uruchomienie (ważna wskazówka dla Androida 13+)

1. Otwórz **ScreenSec** i nadaj uprawnienie **Nakładka na ekran** (`Wyświetlanie nad innymi aplikacjami`).
2. Aby działała lista wyjątków dla konkretnych aplikacji, włącz usługę **ScreenSec — śledzenie wyjątków** w **Ułatwieniach dostępu**.
   - Na **Androidzie 13 i nowszych** dla aplikacji instalowanych ręcznie z APK przełącznik w Ułatwieniach dostępu jest domyślnie zablokowany (*Ustawienia z ograniczeniami*). Aby go odblokować: wejdź w **Ustawienia → Aplikacje → ScreenSec → menu `⋮` (prawy górny róg) → „Zezwól na ustawienia z ograniczeniami”**, a następnie wróć do Ułatwień dostępu.
3. Dodaj kafelek **„Blokada ekranu”** do Szybkich ustawień (na Androidzie 13+ przyciskiem **Dodaj** bezpośrednio w aplikacji).

## Sprzątanie po kompilacji (opcjonalnie)

Po skopiowaniu `app-debug.apk` na telefon możesz bezpiecznie usunąć poniższe katalogi, aby odzyskać całe zajęte miejsce na dysku:

- **Linux**: `rm -rf ~/android-sdk ~/.gradle`
- **Windows (PowerShell)**: `Remove-Item -Recurse -Force "C:\android-sdk", "$env:USERPROFILE\.gradle"`
