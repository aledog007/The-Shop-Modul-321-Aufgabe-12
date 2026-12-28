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
| `services/product-service/`   | Produktkatalog                           | 8081 |
| `services/cart-service/`      | Warenkorb                                | 8082 |
| `services/order-service/`     | Bestellungen und Bestellstatus           | 8083 |
| `services/inventory-service/` | Lagerbestand und Reservationen           | 8084 |
| `services/payment-service/`   | Zahlung (Mockup)                         | 8085 |
| `docs/`                       | Dokumentation                            |      |

Alle Services: Java 21, Spring Boot 4.2, Spring Cloud 2026.0, Maven Wrapper.

## Voraussetzungen

- Java 21
- Node.js 22
- Docker (für die Testcontainers-Tests und später `docker compose up`)

## Starten

*`docker compose up` folgt, sobald die Services lauffähig sind.*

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
