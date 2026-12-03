# Faktury DN — Aplikacja na Androida dla Działalności Nierejestrowanej

Natywna aplikacja Android (Kotlin + Jetpack Compose + Material 3 + Room) do wystawiania faktur i rachunków w ramach **działalności nierejestrowanej** w Polsce.

## Funkcjonalności

- **Wystawianie Faktur (zwolnionych z VAT) oraz Rachunków**:
  - Automatyczna numeracja dokumentów (`FV/RRRR/MM/NNN`, `R/RRRR/MM/NNN`) z możliwością ręcznej edycji.
  - Wybór podstawy prawnej zwolnienia z VAT (np. *art. 113 ust. 1 ustawy o VAT*, *art. 43 ust. 1*) i automatyczna adnotacja o działalności nierejestrowanej (brak CEIDG/REGON).
  - Kwota łączna przeliczana automatycznie oraz zapisywana **słownie po polsku** (np. `jeden tysiąc dwieście złotych 50/100`).
  - Obsługa statusów (`Wersja robocza`, `Wystawiona`, `Opłacona`, `Anulowana`), metod płatności (`Przelew`, `Gotówka`, `BLIK`, `Karta`) i duplikowania dokumentów.
- **Generowanie i podgląd PDF A4**:
  - Generowanie wielostronicowych dokumentów PDF A4 z polskimi znakami (wektorowy `PdfDocument`).
  - Wbudowany podgląd stron PDF na ekranie szczegółów (`PdfRenderer`), szybkie udostępnianie (Share), otwieranie w zewnętrznej aplikacji i drukowanie (`PrintManager`).
- **Kontrola kwartalnego limitu przychodu (2026)**:
  - Śledzenie kwartalnego limitu przychodu dla działalności nierejestrowanej (domyślnie **10 813,50 zł** / kwartał – 225% płacy minimalnej w 2026 r., konfigurowalne w ustawieniach).
  - Alerty wizualne po przekroczeniu 80% limitu oraz ostrzeżenie o 7-dniowym terminie rejestracji w CEIDG przy przekroczeniu.
- **Uproszczona ewidencja sprzedaży i eksport CSV**:
  - Automatyczne zestawienie przychodów wg daty sprzedaży / wykonania usługi (z wykluczeniem wersji roboczych i anulowanych).
  - Możliwość dodawania ręcznych wpisów sprzedaży bez faktury oraz eksportu kwartału do pliku **CSV** (z BOM UTF-8 dla Excela).
- **Książka kontrahentów i profil sprzedawcy**:
  - Lokalna baza SQLite (Room) dla dokumentów, pozycji, kontrahentów i wpisów ewidencji oraz DataStore dla danych sprzedawcy.

## Budowanie i testy

```bash
./gradlew testDebugUnitTest assembleDebug
```

Wymaga Android SDK (API 35) oraz JDK 17+.
