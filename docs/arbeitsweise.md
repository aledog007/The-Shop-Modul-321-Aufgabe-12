# Arbeitsweise

**Team:** Alessio, Simon
**Plattform:** GitHub (Repository, Issues, Pull Requests, GitHub Actions)

## Aufgabenverteilung

- Alle Tasks werden als **GitHub Issues** erfasst und einer Person (Alessio oder Simon) **zugewiesen**.
- Issues und Pull Requests bekommen **Labels**, z. B. `feature`, `bug`, `docs`, `infra`.
- Den Fortschritt sehen wir direkt in den Issues: Checklisten im Issue, Kommentare zum Stand, und ein PR schliesst sein Issue mit `Closes #…` automatisch.
- Zu Beginn jeder Lektion planen wir kurz gemeinsam: offene Issues durchgehen, priorisieren und neu verteilen. So arbeiten nie beide gleichzeitig an derselben Datei.

## Git-Workflow

- Niemand pusht direkt auf `main`. Jede Änderung entsteht auf einem eigenen Branch und kommt über einen **Pull Request (PR)** auf `main`.
- Die Branch-Namen folgen der [Conventional Branch](https://conventionalbranch.org/)-Konvention:
  - `feature/<kurzbeschreibung>`: neue Features (z. B. `feature/order-service`)
  - `fix/<kurzbeschreibung>`: Bugfixes (z. B. `fix/cart-total-rounding`)
  - `docs/<kurzbeschreibung>`: reine Dokumentation
- Commit Messages schreiben wir **auf Englisch** und mit einem der folgenden Präfixe:

| Präfix      | Verwendung                                                        |
|-------------|-------------------------------------------------------------------|
| `added:`    | Neue Funktionalität oder neue Dateien                             |
| `changed:`  | Anpassung an bestehender Funktionalität                           |
| `fixed:`    | Beschreibt **das Problem, das bestand**, nicht die Lösung         |
| `security:` | Sicherheitsrelevante Änderung                                     |

Beispiel: `fixed: cart total was rounded down for prices with three decimals`

## KI-Einsatz (Agent-Workflow)

Der ganze Ablauf als Flussdiagramm steht in [agent-workflow.md](agent-workflow.md).

- Im Repository liegt eine **`AGENTS.md`** mit unseren Projektregeln: Architektur, Coding-Style, Commit-Konvention und was Agents dürfen und was nicht. Alle Agents (z. B. Claude Code, Copilot) richten sich danach.
- **Aufgabenteilung Mensch / Agent:**
  - Der Mensch wählt das Issue aus, definiert die Anforderungen und entscheidet über die Architektur.
  - Der Agent hilft bei der Umsetzung: Code-Entwürfe, Tests, Refactoring, Dokumentation und Vorschläge für Commit Messages.
- **Jeder Commit wird von einer Person geauthored.** Agents dürfen **weder committen noch pushen**. Sie dürfen nur eine Commit Message vorschlagen, die wir selbst prüfen und übernehmen.
- Wir arbeiten in kleinen Schritten: ein Issue ergibt einen Branch, und auf diesem Branch setzt der Agent jeweils einen klar umrissenen Auftrag um. Lieber mehrere kleine Aufträge als ein grosser.
- **Test zuerst:** Für die Fachlogik schreiben wir das erwartete Verhalten selbst als Test. Der Test muss rot sein, erst dann schreibt der Agent die Implementierung.
- **Tests nicht passend machen:** Ändert der Agent einen bestehenden Test, damit er grün wird, begründen wir das in der Commit-Message. Ohne Begründung wird die Änderung zurückgenommen.
- Welche Teile mit KI entstanden sind und mit welchen Tests wir sie geprüft haben, halten wir in [testing.md](testing.md) fest.

## Qualitätssicherung

Agent-Code wird genauso behandelt wie unser eigener Code. Bevor er auf `main` landet, muss er folgende Punkte erfüllen:

1. **Selbst verstehen:** Wer den Agent Code committet, muss ihn erklären können. Was wir nicht verstehen, wird nicht committet.
2. **Tests:** Neue Logik bekommt Tests. Bei Tests, die der Agent geschrieben hat, prüfen wir die **Assertions** gezielt: Testen sie wirklich das gewünschte Verhalten, oder nur, dass irgendetwas zurückkommt?
3. **CI mit GitHub Actions** ([.github/workflows/ci.yml](../.github/workflows/ci.yml)): Jeder Push und jeder PR durchläuft automatisch **Linting** und einen **Build mit Tests**, für die Java-21-Services (Maven, Checkstyle) und für das Next.js-Frontend. Bei PRs prüft die CI zusätzlich, ob **Branch-Name und Commit-Präfixe** unseren Konventionen entsprechen. Ein PR kann erst gemergt werden, wenn der Check «CI passed» grün ist.
4. **Gegenprobe:** Wir bauen absichtlich einen Fehler ein (z. B. eine falsche Summe). Mindestens ein Test muss rot werden, sonst fehlt ein Test.
5. **Gegenseitiges Review:** Jeder PR wird von der **anderen Person** reviewt und approved (Alessio reviewt Simon und umgekehrt). Ohne Approval gibt es keinen Merge.

## Git-Identität und History

- Jede Person committet mit **ihrem eigenen** Git-Namen und ihrer eigenen E-Mail-Adresse, auf ihrem eigenen Gerät. Kein geteilter Account, kein Sammel-Push.
- Hinweis zum Verlauf: **«Alessio Fano»** (Commits vom Laptop) und **«Ale 🐶»** (Merges und Änderungen über die GitHub-Weboberfläche) sind dieselbe Person.
- Beim Pair-Programming kommt der Trailer `Co-authored-by: Name <email>` in die Commit-Message.
- Wir committen regelmässig in kleinen Schritten. Beide tragen zu Code **und** Tests bei.
- Auf `main` und am Tag `abgabe` wird die Geschichte nicht umgeschrieben: kein Force-Push, kein Rebase, kein Verschieben des Tags.

## Repository-Einstellungen (GitHub)

- **Branch Protection Rule für `main`:** «Require a pull request before merging» ist aktiv. Direktes Pushen auf `main` ist gesperrt.
- **Require status checks to pass:** Ein PR lässt sich nur mergen, wenn der GitHub-Actions-Workflow (Lint und Build) erfolgreich war.
- **Kein Squash:** In den Repository Settings unter «Pull Requests» ist nur «Allow merge commits» aktiv, «Squash merging» und «Rebase merging» sind deaktiviert. Wir mergen mit einem Merge-Commit, damit die vollständige Git-History erhalten bleibt.
- **Require approvals:** Jeder PR braucht mindestens 1 Approval der anderen Person.
- **Do not allow bypassing:** Die Regeln gelten auch für Admins.
- **Tag-Ruleset `abgabe`:** Der Tag kann nicht verschoben oder gelöscht werden.
