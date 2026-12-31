# Bestelldurchlauf

> Stand 29.12.2026: Beschrieben ist der Zielzustand für die Abgabe. Die Schritte ab `order-created` sind noch in
> Arbeit (#18, #24), ebenso die JWT-Prüfung am Gateway (#16).

## In Kürze

1. Die Kundin meldet sich an und bekommt ein JWT. Das Gateway prüft es bei jeder Anfrage.
2. Sie legt Produkte in den **Warenkorb**. Der `cart-service` holt Name, Preis und Bestand beim `inventory-service`.
3. Sie **bestellt**. Der `order-service` liest den Warenkorb und speichert die Bestellung als `PENDING`.
4. Er meldet die Bestellung über Kafka (`order-created`) und antwortet sofort, ohne auf das Lager zu warten.
5. Der `inventory-service` **reserviert** alle Positionen oder keine:
   - genug Bestand → `stock-reserved`: Die Bestellung wird `CONFIRMED`, der Warenkorb wird geleert.
   - zu wenig Bestand → `stock-rejected`: Die Bestellung wird `REJECTED`, der Warenkorb bleibt.
6. Das Frontend fragt den Status ab, bis er nicht mehr `PENDING` ist.

## Ablauf

```mermaid
sequenceDiagram
    actor K as Kundin
    participant G as api-gateway
    participant C as cart-service
    participant O as order-service
    participant Q as Kafka
    participant I as inventory-service

    K->>G: POST /api/cart/items
    G->>C: weiterleiten mit X-User-Id
    C->>I: GET /api/products/1 (Feign)
    I-->>C: Name, Preis, Bestand
    C-->>K: 200 Warenkorb

    K->>G: POST /api/orders
    G->>O: weiterleiten mit X-User-Id
    O->>C: GET /api/cart (Feign)

    alt cart-service nicht erreichbar
        O-->>K: 503, nichts gespeichert
    else Warenkorb gelesen
        C-->>O: Warenkorb
        O->>O: Bestellung PENDING speichern
        O->>Q: order-created
        O-->>K: 201 Bestellung PENDING
        Q->>I: order-created

        alt genug Bestand
            I->>I: Bestand reduzieren, Reservation speichern
            I->>Q: stock-reserved
            Q->>O: stock-reserved
            O->>O: CONFIRMED
            Q->>C: stock-reserved
            C->>C: Warenkorb leeren
        else zu wenig Bestand
            I->>Q: stock-rejected
            Q->>O: stock-rejected
            O->>O: REJECTED
        end
    end

    K->>G: GET /api/orders/7
    G->>O: weiterleiten mit X-User-Id
    O-->>K: CONFIRMED oder REJECTED
```

Antworten an die Kundin laufen ebenfalls über das Gateway. Im Diagramm sind sie zur Übersicht direkt gezeichnet.

**Warum kann eine Bestellung abgelehnt werden, obwohl der Warenkorb den Bestand prüft?** Der Warenkorb reserviert nichts.
Zwischen Hinzufügen und Bestellen kann jemand anderes das letzte Stück kaufen. Verbindlich ist darum nur die Prüfung im
`inventory-service` beim Reservieren.

## Der Durchlauf als Testfall

### Testfall 1: Bestellung wird bestätigt

**Ausgangslage:** frisch gestartet, Testprodukte vorhanden (Tasse 19.90, Bestand 10; Teller 12.50, Bestand 20).

| Schritt | Eingabe | Erwartet |
|---|---|---|
| 1 | registrieren und anmelden | 201, danach 200 mit Token |
| 2 | 2 Tassen und 1 Teller in den Warenkorb legen | 200, Total 52.30 |
| 3 | `POST /api/orders` | 201, Status `PENDING`, Total 52.30 |
| 4 | `GET /api/orders/{id}` wiederholen | nach kurzer Zeit `CONFIRMED` |

**Was am Ende wo sein muss:**

| Ort | Erwartet |
|---|---|
| `order-db` | eine Bestellung `CONFIRMED` mit 2 Positionen, Total 52.30 |
| `inventory-db` | Bestand Tasse 8, Teller 19; Reservation mit 2 Positionen |
| `cart-db` | keine Zeilen für diese Benutzerin |

### Testfall 2: Bestellung wird abgelehnt

**Ausgangslage:** Wasserflasche mit Bestand 5. Anna und Ben legen je 3 in den Warenkorb. Beides klappt, weil der
Warenkorb nichts reserviert.

| Schritt | Eingabe | Erwartet |
|---|---|---|
| 1 | Anna bestellt | `CONFIRMED`, Bestand 2 |
| 2 | Ben bestellt | 201 `PENDING`, danach `REJECTED` |

**Am Ende:** Der Bestand ist weiterhin 2, für Bens Bestellung gibt es keine Reservation, und sein Warenkorb enthält noch
immer 3 Flaschen.

## Was passiert, wenn etwas ausfällt?

| Ausfall | Auswirkung |
|---|---|
| `inventory-service` beim Hinzufügen | 503, der Warenkorb bleibt unverändert und kann weiter angezeigt werden |
| `cart-service` beim Bestellen | 503, es wird keine Bestellung gespeichert |
| Kafka beim Bestellen | Die Bestellung ist gespeichert, bleibt aber `PENDING`. Die Kundin kann nach 3 Sekunden einen Fehler 500 sehen |
| `inventory-service` nach dem Bestellen | Die Bestellung bleibt `PENDING`. Die Nachricht wartet in Kafka und wird verarbeitet, sobald der Service wieder läuft |
| dieselbe Nachricht kommt zweimal | Der Bestand wird nur einmal reduziert, das Lager erkennt die `orderId` |
