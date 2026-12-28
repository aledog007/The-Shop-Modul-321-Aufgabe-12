# Projektdefinition – The Shop

**Team:** Alessio, Simon
**Modul:** 321 – Verteilte Systeme programmieren

## Ausgangslage

Zum Abschluss von Modul 321 setzen wir zu zweit einen kleinen Online-Shop mit Microservices um. Die Anwendung
muss nicht fertig sein, aber sie soll die Idee der ganzen Anwendung zeigen, und die wichtigsten Teile sollen
laufen: Gateway, Eureka, Feign, Kafka und Circuit Breaker.

## Ziel

Eine Kundin kann sich registrieren, Produkte ansehen, Artikel in den Warenkorb oder auf die Merkliste legen und
eine Bestellung aufgeben. Das Lager reserviert den Bestand, die Bestellung wird bestätigt oder abgelehnt.
Der ganze Durchlauf startet mit `docker compose up` und wird von einem End-to-End-Test automatisch geprüft.

## Umfang (Scope)

**Im Scope**
- Registrierung und Login mit E-Mail und Passwort
- Produktkatalog anzeigen
- Warenkorb (Produkte hinzufügen und entfernen)
- Merkliste (Artikel merken, entfernen, in den Warenkorb legen)
- Bestellung aufgeben
- Lagerbestand prüfen und reservieren
- Bestellstatus abfragen

**Nicht im Scope**
- Zahlung (weder echt noch simuliert)
- Rollen, Admin-Oberfläche, Passwort zurücksetzen
- Produktiver Betrieb in der Cloud

## Anforderungen

| ID   | Anforderung                                                              | Priorität |
|------|--------------------------------------------------------------------------|-----------|
| F-01 | Produkte können über eine API abgefragt werden                           | Muss      |
| F-02 | Eine Bestellung mit mehreren Positionen kann erstellt werden             | Muss      |
| F-03 | Beim Bestellen wird der Lagerbestand geprüft und reserviert              | Muss      |
| F-04 | Reicht der Bestand nicht, wird die Bestellung abgelehnt                  | Muss      |
| F-05 | Der Bestellstatus kann abgefragt werden                                  | Muss      |
| F-06 | Ein einfaches Frontend zeigt den ganzen Bestelldurchlauf                 | Muss      |
| F-07 | Artikel können auf eine Merkliste gelegt und wieder entfernt werden     | Muss      |
| F-08 | Registrierung und Login; Warenkorb, Merkliste und Bestellung nur angemeldet | Muss  |
| NF-01| Jeder Service läuft in einem eigenen Docker-Container                    | Muss      |
| NF-02| Fällt ein Service aus, stürzen die anderen nicht ab                      | Muss      |
| NF-03| Jeder Service hat automatisierte Tests, die in GitHub Actions laufen     | Muss      |
| NF-04| Passwörter nur gehasht, Secrets nicht im Code                            | Muss      |

## Technologien

- Sprache / Framework: Java 21 mit Spring Boot 4, Frontend mit Next.js (React)
- Infrastruktur: API-Gateway (Spring Cloud Gateway), Service Discovery (Eureka)
- Kommunikation: REST mit Feign-Clients (synchron), Kafka (asynchron)
- Fehlerbehandlung: Circuit Breaker mit Fallback (Resilience4j)
- Schnittstellendoku: Swagger (springdoc-openapi)
- Monitoring: Actuator, Prometheus, Grafana
- Tests: JUnit 5, AssertJ, Mockito, Testcontainers, WireMock, REST Assured, Awaitility, JaCoCo
- Datenbank: MariaDB (eine pro Service), Zugriff mit Spring Data JPA / Hibernate
- Messaging: Kafka (Topics `order-created`, `stock-reserved`, `stock-rejected`)
- Authentisierung: JWT, geprüft am Gateway
- Containerisierung: Docker Compose (wir entwickeln mit Podman, siehe [architektur.md](architektur.md))
- CI/CD: GitHub Actions

## Meilensteine

| Meilenstein                                      | Datum |
|--------------------------------------------------|-------|
| Projektdefinition, Architektur, Arbeitsweise     | 11.12.2026 |
| Grundgerüst der Services und docker-compose      | 21.12.2026 |
| Bestelldurchlauf End-to-End lauffähig            | 30.12.2026 |
| Fehlerbehandlung, Tests, Dokumentation fertig    | 03.01.2027 |
| Abgabe (Tag `abgabe`)                            | 05.01.2027 |
| Code-Gespräch                                    | ab 08.01.2027 |
