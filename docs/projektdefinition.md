# Projektdefinition – The Shop

**Team:** Alessio, Simon
**Modul:** 321 – Verteilte Systeme programmieren

> Die Abschnitte mit *TODO* noch an euer konkretes Projekt anpassen.

## Ausgangslage


## Ziel


## Umfang (Scope)

**Im Scope**
- Produktkatalog anzeigen
- Warenkorb (Produkte hinzufügen und entfernen)
- Bestellung aufgeben
- Lagerbestand prüfen und reservieren
- Zahlung (simuliert, kein echter Zahlungsanbieter)
- Bestellstatus abfragen
- Registrierung/Login

**Nicht im Scope**
- Echte Zahlungsabwicklung (Kreditkarte, TWINT usw.)
- Benutzerverwaltung
- Produktiver Betrieb in der Cloud

## Anforderungen

| ID   | Anforderung                                                              | Priorität |
|------|--------------------------------------------------------------------------|-----------|
| F-01 | Produkte können über eine API abgefragt werden                           | Muss      |
| F-02 | Eine Bestellung mit mehreren Positionen kann erstellt werden             | Muss      |
| F-03 | Beim Bestellen wird der Lagerbestand geprüft und reserviert              | Muss      |
| F-04 | Die Zahlung wird simuliert; bei Fehlschlag wird die Bestellung storniert | Muss      |
| F-05 | Der Bestellstatus kann abgefragt werden                                  | Muss      |
| F-06 | Ein einfaches Frontend zeigt Produkte und Bestellungen an                | Kann      |
| NF-01| Jeder Service läuft in einem eigenen Docker-Container                    | Muss      |
| NF-02| Fällt ein Service aus, stürzen die anderen nicht ab                      | Muss      |
| NF-03| Jeder Service hat automatisierte Tests, die in GitHub Actions laufen     | Muss      |

## Technologien *(TODO: anpassen)*

- Sprache / Framework: Java 21 mit Spring Boot 4, Frontend mit Next.js (React)
- Infrastruktur: API-Gateway (Spring Cloud Gateway), Service Discovery (Eureka)
- Kommunikation: REST mit Feign-Clients (synchron), Kafka (asynchron)
- Fehlerbehandlung: Circuit Breaker mit Fallback (Resilience4j)
- Schnittstellendoku: Swagger (springdoc-openapi)
- Monitoring: Actuator, Prometheus, Grafana
- Tests: JUnit 5, AssertJ, Mockito, Testcontainers, WireMock, REST Assured, Awaitility, JaCoCo
- Datenbank: MariaDB (eine pro Service)
- Containerisierung: Docker, docker-compose
- CI/CD: GitHub Actions

## Meilensteine *(TODO: Daten eintragen)*

| Meilenstein                                      | Datum |
|--------------------------------------------------|-------|
| Projektdefinition, Architektur, Arbeitsweise     |       |
| Grundgerüst der Services und docker-compose      |       |
| Bestelldurchlauf End-to-End lauffähig            |       |
| Fehlerbehandlung, Tests, Dokumentation fertig    |       |
| Abgabe / Präsentation                            |       |
