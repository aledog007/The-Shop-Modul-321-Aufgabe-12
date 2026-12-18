# AGENTS.md – Regeln für KI-Agenten

Diese Regeln gelten für alle KI-Agenten (Claude Code, Copilot, Cursor usw.), die in diesem Repository arbeiten.

## Projekt
- «The Shop»: ein verteilter Online-Shop (Modul 321). Team: Alessio, Simon.
- Architektur siehe [docs/architektur.md](docs/architektur.md), Bestellablauf siehe [docs/bestelldurchlauf.md](docs/bestelldurchlauf.md).

## Was Agents dürfen
- Code, Tests und Dokumentation für das zugewiesene Issue schreiben
- Bestehenden Code erklären und Refactorings vorschlagen
- Commit Messages **vorschlagen**

## Was Agents nicht dürfen
- **Keine Commits erstellen und nichts pushen.** Das macht immer ein Mensch.
- Nicht auf `main` arbeiten
- Keine Secrets, Passwörter oder Tokens in den Code schreiben
- Keine neuen Dependencies ohne Rückfrage hinzufügen
- Keine Dateien ausserhalb des Auftrags ändern

## Tests (Vorgabe aus dem Auftrag)
- Für Fachlogik schreibt der Mensch zuerst den Test, er muss rot sein. Erst dann implementiert der Agent.
- Bestehende Tests nur ändern, wenn der Mensch das ausdrücklich verlangt. Die Begründung gehört in die Commit-Message.
- Keine Tests ohne sinnvolle Assertion und keine Tests, die nur Mocks prüfen.

## Konventionen
- Code und Commit Messages auf Englisch, Dokumentation auf Deutsch
- Commit-Präfixe: `added:`, `changed:`, `fixed:` (beschreibt das Problem), `security:`
- Branches: `feature/...`, `fix/...`, `docs/...`
- Jeder Service besitzt seine eigene Datenbank. Kein Zugriff auf die DB eines anderen Services.
- Neue Logik bekommt Tests mit aussagekräftigen Assertions.

## Vor der Übergabe an den Menschen
- Linter und Tests lokal ausführen und das Ergebnis melden
- Kurz zusammenfassen, was geändert wurde und warum
