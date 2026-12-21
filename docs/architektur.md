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
([`monitoring/prometheus.yml`](../monitoring/prometheus.yml)). Grafana hat Prometheus automatisch als Datenquelle.
Logs: `docker compose logs -f <service>`.
