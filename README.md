# Planer

Planer dnia: strona (PWA) z logowaniem przez Supabase, aplikacja na Androida i aplikacja na zegarek.

| Folder / plik | Co to jest |
|---|---|
| `web/` | strona. `config.js` zawiera adres i klucz publishable z Supabase (to klucz publiczny; danych pilnują reguły z `supabase.sql`) |
| `worker.js`, `wrangler.jsonc` | Cloudflare Worker, który podaje stronę pod adresem `planer.klotusie.workers.dev` |
| `wgraj.cmd` | wgrywa stronę na Cloudflare |
| `android/` | aplikacja na telefon (`app/`) i na zegarek (`wear/`) |
| `supabase.sql` | tabela i reguły bezpieczeństwa w Supabase |
| `INSTRUKCJA.txt` | pierwsza konfiguracja Supabase |

Prywatne pliki (`dane.json`, inne pliki `.json` i `.ics` z głównego folderu) oraz pliki APK nie trafiają do repozytorium. Pilnuje tego `.gitignore`.

## Wgrywanie strony

**Z komputera:** kliknij dwa razy `wgraj.cmd` (wymaga [Node.js](https://nodejs.org)). Za pierwszym razem otworzy się logowanie do Cloudflare.

**Automatycznie po każdej zmianie na GitHubie** (ustawiasz raz): w panelu Cloudflare wejdź w Workers & Pages → `planer` → Settings → Builds → Connect, wybierz to repozytorium i gałąź `main`. Polecenie wdrożenia zostaw domyślne (`npx wrangler deploy`). Od tej pory każdy push do `main` sam aktualizuje stronę.

## Aplikacja Android

Otwórz w Android Studio folder `android` (File → Open). Przy pierwszej synchronizacji pobierze Gradle 9.6.0 i wtyczkę Android 9.0.0 (Android Studio ma Javę 25, której starsze wersje Gradle nie obsługują); jeśli zaproponuje aktualizację wtyczki, możesz się zgodzić.

Obie aplikacje można też zbudować z terminala:

```powershell
powershell -ExecutionPolicy Bypass -File android\build.ps1
```

Wynik: `Planer.apk` i `Planer-zegarek.apk` w głównym folderze. Podpisuje je klucz deweloperski `%USERPROFILE%\.android\debug.keystore`. Ten sam klucz jest potrzebny do aktualizacji zainstalowanej aplikacji.

Kod aplikacji: `android/app/src/main/java/pl/planer/app/`. Strona przekazuje do niej dane przez `window.AndroidPlaner.sync(...)`.
