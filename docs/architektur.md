# Architektur

> Stand 29.12.2026: Beschrieben ist der Zielzustand für die Abgabe. Noch in Arbeit sind die JWT-Prüfung am Gateway
> (#16) und der Kafka-Teil in `order-service` und `inventory-service` (#18, #24).

The Shop besteht aus fünf Fachservices. Jeder hat eine klar abgegrenzte Aufgabe und eine eigene Datenbank.
Von aussen führt der Weg immer über das API-Gateway.

**Synchrone Aufrufe (REST) und Datenbanken**

```mermaid
flowchart TD
    FE["frontend"] -->|"REST mit JWT"| GW["api-gateway"]
    GW -.-|"Adressen"| EUR["eureka-server"]

    GW --> ACC["account-service"]
    GW --> WISH["wishlist-service"]
    GW --> ORD["order-service"]
    GW --> CART["cart-service"]
    GW --> INV["inventory-service"]

    ORD -->|"Feign"| CART
    CART -->|"Feign"| INV

    ACC --> ACCDB[("account-db")]
    WISH --> WISHDB[("wishlist-db")]
    ORD --> ORDDB[("order-db")]
    CART --> CARTDB[("cart-db")]
    INV --> INVDB[("inventory-db")]
```

Alle Services melden sich bei Eureka an. Zur Übersicht ist nur die Verbindung zum Gateway gezeichnet.

**Asynchrone Nachrichten (Kafka-Topics)**

```mermaid
flowchart LR
    ORD["order-service"] --> T1(["order-created"])
    T1 --> INV["inventory-service"]
    INV --> T2(["stock-reserved"])
    INV --> T3(["stock-rejected"])
    T2 --> ORD2["order-service:<br/>CONFIRMED"]
    T2 --> CART["cart-service:<br/>Warenkorb leeren"]
    T3 --> ORD3["order-service:<br/>REJECTED"]
```

## Was jeder Service macht

| Service | Aufgabe | Redet mit |
|---|---|---|
| `api-gateway` | Einziger Eingang. Leitet Anfragen weiter, prüft das JWT und setzt den Header `X-User-Id` | allen Fachservices |
| `eureka-server` | Telefonbuch: kennt die Adresse jeder laufenden Instanz | – |
| `account-service` | Registrierung und Login, speichert Passwörter als BCrypt-Hash und stellt das JWT aus | – |
| `inventory-service` | Produkte und Bestand, reserviert den Bestand für Bestellungen | Kafka |
| `cart-service` | Warenkorb pro Benutzer mit Total, prüft beim Hinzufügen den Bestand | `inventory-service` (Feign), Kafka |
| `order-service` | Macht aus dem Warenkorb eine Bestellung und führt ihren Status | `cart-service` (Feign), Kafka |
| `wishlist-service` | Merkliste pro Benutzer | – |

Alle Endpunkte, Statuscodes und Nachrichten stehen in [contracts.md](contracts.md). Wie eine Bestellung durch die
Services läuft, zeigt [bestelldurchlauf.md](bestelldurchlauf.md).

## Wie die Services miteinander reden

**Synchron mit Feign**, wenn die Antwort sofort nötig ist: Ohne Preis und Bestand kann der `cart-service` nichts in den
Warenkorb legen, ohne Warenkorb kann der `order-service` keine Bestellung anlegen.

**Asynchron mit Kafka**, wenn niemand warten muss: Die Bestellung wird sofort als `PENDING` gespeichert, das Lager
reserviert danach. Ist der `inventory-service` gerade nicht erreichbar, bleibt die Nachricht in Kafka und wird
verarbeitet, sobald er wieder läuft. Die Bestellung geht nicht verloren.

**Eureka:** Jeder Service meldet sich beim Start mit seinem Namen an. Gateway und Feign rufen Services nur über diesen
Namen auf (z. B. `lb://cart-service`). So steht keine feste Adresse im Code, und bei mehreren Instanzen werden die
Anfragen verteilt.

**Circuit Breaker (Resilience4j):** Beide Feign-Aufrufe sind abgesichert. Antwortet der andere Service nicht innert
3 Sekunden oder mit einem Fehler, kommt ein Fallback mit Status **503** und klarer Meldung. Schlagen 5 der letzten
10 Aufrufe fehl, wird der andere Service 10 Sekunden lang gar nicht mehr aufgerufen. So warten Benutzer nicht unnötig,
und der gestörte Service kann sich erholen.

## Datenhaltung

**Warum eine Datenbank pro Service?**
- **Unabhängig:** Ein Service kann seine Tabellen ändern, ohne dass ein anderer kaputtgeht.
- **Ausfallsicher:** Fällt `wishlist-db` aus, kann man weiterhin bestellen.
- **Klare Zuständigkeit:** Nur der `inventory-service` ändert den Bestand. Niemand kann daran vorbei in die Tabelle
  schreiben.

Der Preis dafür: Es gibt keine Joins und keine gemeinsame Transaktion über Services hinweg. Darum kopiert der Warenkorb
Name und Preis des Produkts, und der Bestellstatus stimmt erst nach einem kurzen Moment (Eventual Consistency).

**Warum MariaDB?**
- **Transaktionen:** Das Lager muss alle Positionen einer Bestellung reservieren oder keine.
- **Regeln in der Datenbank:** `UNIQUE` und Primärschlüssel verhindern doppelte E-Mails und doppelte Zeilen im
  Warenkorb, auch wenn zwei Anfragen gleichzeitig kommen.
- **Passt zu den Daten:** Bestellungen, Positionen und Produkte haben feste Felder und klare Beziehungen.
- Open Source, und Spring Data JPA unterstützt sie direkt.

Alle Services verwenden dasselbe Produkt, damit wir nur eine Datenbank kennen und betreiben müssen. Technisch könnte
jeder Service eine andere verwenden.

## Warum die Ports 8081–8085 offen sind

Die Fachservices sind auf dem eigenen Rechner direkt erreichbar, damit wir Swagger öffnen und Fehler suchen können.
**Produktiv wäre nur das Gateway offen.** Die Services vertrauen nämlich dem Header `X-User-Id`: Wer sie direkt aufruft,
könnte sich als beliebiger Benutzer ausgeben. Über das Gateway geht das nicht, weil es den Header immer neu aus dem JWT
setzt.

## Betrieb mit Docker Compose

Die ganze Anwendung startet mit einer Datei: [`docker-compose.yml`](../docker-compose.yml).
Alle Container haben einen festen Namen, Services erreichen sich im Docker-Netz über diesen Namen.

| Container           | Image / Build                 | Port (Host) | Zweck                         |
|---------------------|-------------------------------|-------------|-------------------------------|
| eureka-server       | services/Dockerfile           | 8761        | Service Discovery             |
| api-gateway         | services/Dockerfile           | 8080        | Einstiegspunkt                |
| kafka               | apache/kafka 4.1 (KRaft)      | –           | Messaging, 1 Partition        |
| account-service     | services/Dockerfile           | 8081        | Registrierung, Login          |
| cart-service        | services/Dockerfile           | 8082        | Warenkorb                     |
| order-service       | services/Dockerfile           | 8083        | Bestellung                    |
| inventory-service   | services/Dockerfile           | 8084        | Produkte, Lager               |
| wishlist-service    | services/Dockerfile           | 8085        | Merkliste                     |
| account-db … wishlist-db | mariadb 11.4             | –           | eine Datenbank pro Service    |
| frontend            | frontend/Dockerfile           | 3000        | Next.js                       |
| prometheus          | prom/prometheus               | 9090        | sammelt Metriken              |
| grafana             | grafana/grafana               | 3001        | Dashboards                    |

**Entscheide**
- **Ein Dockerfile für alle Spring-Services** ([`services/Dockerfile`](../services/Dockerfile)): Der Ordnername wird als
  Build-Argument übergeben. So gibt es nur eine Stelle für das Image.
- **Datenbanken sind nicht von aussen erreichbar** (kein Port nach aussen). Nur der eigene Service greift auf seine DB zu.
- **Passwörter** stehen in `.env` (nicht im Git), Vorlage ist `.env.example`.
- **Hibernate** (Spring Data JPA) legt die Tabellen beim Start an (`ddl-auto=update`). Das reicht für dieses
  Projekt; produktiv würde man Migrationen mit Flyway verwenden.
- **Startreihenfolge:** Ein Service startet erst, wenn seine Datenbank «healthy» ist.
- **Daten bleiben erhalten** in Docker-Volumes, `docker compose down -v` löscht sie.

## Docker oder Podman
Der Auftrag gibt Docker und Docker Compose vor. Unsere `docker-compose.yml` und das Dockerfile halten sich an
den offenen Standard (Compose Specification, OCI-Images). Darum laufen sie **unverändert** mit beiden Werkzeugen:
`docker compose up` oder `podman compose up`.

Wir entwickeln selbst mit **Podman**:
- **Kein Daemon mit Root-Rechten:** Container laufen rootless. Bricht ein Prozess aus einem Container aus,
  hat er nur die Rechte des Benutzers.
- **Keine Lizenzkosten:** Docker Desktop ist in grösseren Firmen kostenpflichtig, Podman ist Open Source.
- **Kompatibel:** `podman compose` nutzt intern `docker-compose`, und die Docker-Befehle funktionieren mit `podman`.

Wir haben beide Wege getestet (Build, Start, Healthcheck der Datenbank). Die Lehrperson kann also mit Docker
starten, wir arbeiten mit Podman.

**Achtung bei Podman:** Die Podman-VM braucht genug Speicher für 8 Java-Services, 5 Datenbanken und Kafka:
`podman machine set --cpus 6 --memory 12288` (Maschine vorher stoppen).

**Tests mit Testcontainers:** Testcontainers sucht Docker unter `/var/run/docker.sock`. Auf macOS leitet Podman
diesen Pfad auf seinen eigenen Socket um (`podman-mac-helper`, wird bei der Installation eingerichtet).
`./mvnw verify` läuft deshalb ohne Anpassung auch mit Podman.

## Monitoring
Jeder Service hat Spring Boot Actuator mit Micrometer. Prometheus liest alle 5 s `/actuator/prometheus` aus
([`monitoring/prometheus.yml`](../monitoring/prometheus.yml)). Grafana lädt die Datenquelle und das
Dashboard «The Shop» ([`monitoring/grafana-dashboard.json`](../monitoring/grafana-dashboard.json)) beim Start automatisch
und zeigt es als Startseite. Was ein Panel misst, steht im «i» neben dem Titel.

| Was | Wo | Wofür bei der Fehlersuche |
|---|---|---|
| Dashboard | http://localhost:3001 (admin / Passwort aus `.env`) | **Hier anfangen:** Welcher Service ist DOWN, hat 5xx oder ist langsam? Ist ein Circuit Breaker OPEN? |
| Logs | `docker compose logs -f <service>` | Warum? Zuerst der Service, der DOWN ist, dann der Aufrufer. Beispiel im `order-service`: `No servers available for service: cart-service` (erscheint erst nach etwa 30 s, vorher laufen die Aufrufe ohne Logeintrag ins Timeout) |
| Health | `http://localhost:<Port>/actuator/health` | Antwortet der Service selbst? |
| Eureka | http://localhost:8761 | Ist der Service angemeldet? Sonst finden ihn Gateway und Feign nicht |
| Metriken (Prometheus) | http://localhost:9090, unter «Status» → «Target health» | Eigene Abfragen. Warum kann Prometheus einen Service nicht lesen? |
| Rohe Metriken | `http://localhost:<Port>/actuator/prometheus` | Gibt es eine Metrik überhaupt? |

**5xx richtig lesen:** Fällt der `cart-service` aus, zeigen auch `order-service` und `api-gateway` 5xx, weil sie den
Fehler weitergeben. Die Ursache ist der Service, der DOWN ist oder den der offene Circuit Breaker aufruft.
Nach dem Neustart eines Service kann es 1–2 Minuten dauern, bis die anderen ihn über Eureka wieder finden. Der Circuit
Breaker schliesst erst nach 10 Testaufrufen.
