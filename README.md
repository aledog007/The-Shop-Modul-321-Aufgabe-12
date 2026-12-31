# The Shop – Modul 321 Aufgabe 12

Verteilter Online-Shop mit Microservices.

**Autoren:** Alessio Fano, Simon Schiller

> Stand: Projekt-Initialisierung. Die Services sind leere Spring-Boot-Grundgerüste, die Fachlogik folgt.

## Struktur

| Ordner                        | Aufgabe                                  | Port |
|-------------------------------|------------------------------------------|------|
| `frontend/`                   | Next.js (React, TypeScript)              | 3000 |
| `services/eureka-server/`     | Service Discovery (Eureka)               | 8761 |
| `services/api-gateway/`       | API-Gateway, Authentisierung             | 8080 |
| `services/account-service/`   | Registrierung, Login (JWT)               | 8081 |
| `services/cart-service/`      | Warenkorb                                | 8082 |
| `services/order-service/`     | Bestellungen und Bestellstatus           | 8083 |
| `services/inventory-service/` | Produkte, Lagerbestand, Reservationen    | 8084 |
| `services/wishlist-service/`  | Merkliste                                | 8085 |
| `monitoring/`                 | Prometheus- und Grafana-Konfiguration    |      |
| `docs/`                       | Dokumentation                            |      |

Alle Services: Java 21, Spring Boot 4.2, Spring Cloud 2026.0, Maven Wrapper.

## Voraussetzungen

- Java 21
- Node.js 22
- Docker mit Docker Compose **oder** Podman mit `podman compose` (mind. 12 GB RAM für die VM)

## Starten

```bash
cp .env.example .env               # einmalig: eigene Passwörter in .env eintragen
docker compose up --build --wait   # baut und startet alles, kehrt zurück, sobald alles bereit ist
```

`--wait` startet im Hintergrund und endet mit einem Fehler, wenn ein Container nicht «healthy» wird.
Ohne `--wait` laufen die Logs im Terminal mit.

**Mit Podman** (so arbeiten wir selbst, Begründung in [docs/architektur.md](docs/architektur.md#docker-oder-podman)):

```bash
podman machine start               # einmalig nach dem Neustart des Rechners
podman compose up --build --wait   # gleiche docker-compose.yml, gleiche Befehle mit "podman" statt "docker"
```

| Was                  | URL                                    |
|----------------------|----------------------------------------|
| Frontend             | http://localhost:3000                  |
| API-Gateway          | http://localhost:8080                  |
| Eureka-Dashboard     | http://localhost:8761                  |
| Swagger (pro Service)| http://localhost:808X/swagger-ui.html  |
| Prometheus           | http://localhost:9090                  |
| Grafana              | http://localhost:3001 (admin / Passwort aus `.env`) |

```bash
docker compose ps                       # Status aller Container
docker compose logs -f cart-service     # Logs eines Service
docker compose stop inventory-service   # Ausfall simulieren (Circuit Breaker testen)
docker compose down -v                  # alles stoppen und Datenbanken löschen
```

Für die Arbeit ohne Internet vorher einmal `docker compose pull` und `docker compose build` ausführen.

Sind Port 8080 oder 3000 schon belegt: `GATEWAY_PORT=18080 FRONTEND_PORT=13000 docker compose up`.

## Tests

```bash
# Alle Tests eines Service (Unit- und Integrationstests, JaCoCo-Bericht unter target/site/jacoco/)
cd services/<service> && ./mvnw verify

# Frontend: Lint und Build
cd frontend && npm ci && npm run lint && npm run build
```

*Der Befehl für alle Tests auf einmal und der End-to-End-Test folgen.*

## Dokumentation

- [Projektdefinition](docs/projektdefinition.md)
- [Architektur](docs/architektur.md)
- [Bestelldurchlauf](docs/bestelldurchlauf.md)
- [Schnittstellen zwischen den Services](docs/contracts.md)
- [Arbeitsweise](docs/arbeitsweise.md)
- [Regeln für KI-Agenten](AGENTS.md)
