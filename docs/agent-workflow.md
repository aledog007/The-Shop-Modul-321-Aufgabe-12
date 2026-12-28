# Agent-Workflow

Regel: **Der Agent schreibt nur Code, wenn ein Mensch vorher einen roten Test committet hat.**
Das ist nicht nur ein Versprechen in der [`AGENTS.md`](../AGENTS.md): Das Skript
[`scripts/agent-loop.sh`](../scripts/agent-loop.sh) und die CI prüfen es.

## Der ganze Ablauf

```mermaid
flowchart TD
    I["GitHub Issue<br/>(einer Person zugewiesen)"] --> B["Branch feature/..."]
    B --> T["Mensch schreibt den Test"]
    T --> R{"Test rot?"}
    R -- nein --> T
    R -- ja --> C1["Mensch committet den Test<br/>added: failing test for ..."]

    C1 --> S

    subgraph S ["scripts/agent-loop.sh"]
        direction TB
        G1{"Auf main?"} -- ja --> STOP1["Abbruch"]
        G1 -- nein --> G2{"Test committet<br/>und rot?"}
        G2 -- nein --> STOP2["Abbruch:<br/>zuerst Test schreiben"]
        G2 -- ja --> AG["Agent implementiert<br/>Regeln aus AGENTS.md<br/>darf nicht committen"]
        AG --> G3{"Tests verändert?"}
        G3 -- ja --> STOP3["Abgelehnt"]
        G3 -- nein --> G4{"./mvnw verify grün?"}
        G4 -- nein --> STOP4["Mensch übernimmt"]
    end

    G4 -- ja --> RV["Mensch liest den Diff<br/>und macht die Gegenprobe"]
    RV --> C2["Mensch committet selbst"]
    C2 --> PR["Pull Request"]
    PR --> CI{"CI: Lint, Tests,<br/>Branch-Name, Commit-Präfix"}
    CI -- rot --> C2
    CI -- grün --> REV{"Review durch Partner"}
    REV -- Änderungen --> C2
    REV -- approved --> M["Merge auf main<br/>(kein Squash)"]
```

## Wer macht was

| Schritt                                | Mensch | Agent | Automatisch |
|----------------------------------------|:------:|:-----:|:-----------:|
| Issue planen und zuweisen              | ✅     |       |             |
| Test für die Fachlogik schreiben       | ✅     |       |             |
| Prüfen, ob der Test rot ist            |        |       | ✅ Skript   |
| Implementierung                        |        | ✅    |             |
| Prüfen, ob Tests unverändert sind      |        |       | ✅ Skript   |
| Alle Tests und Checkstyle              |        |       | ✅ Skript, CI |
| Diff lesen, Gegenprobe                 | ✅     |       |             |
| Commit                                 | ✅     |       |             |
| Review und Merge                       | ✅ Partner |   |             |

Konfiguration, Docker, Doku und Tests darf der Agent auch ohne Skript im Chat schreiben. Ein Mensch prüft und
committet sie wie jeden anderen Code. Das Skript ist für die Fachlogik gedacht.

## Skript starten

```bash
./scripts/agent-loop.sh cart-service CartServiceTest "reject quantity <= 0 with 400"
```

Der Agent darf nur Dateien lesen und schreiben und `./mvnw` ausführen. Kein `git commit`, kein `git push`.
So steht im Git-Verlauf vor jeder KI-Implementierung ein Test-Commit eines Menschen.
