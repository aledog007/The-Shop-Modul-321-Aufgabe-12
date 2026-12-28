# Schnittstellen zwischen den Services

Hier legen wir fest, wie die Services miteinander reden. Wer eine Schnittstelle ändert, passt zuerst diese
Datei an (eigener PR, Review durch den Partner), danach den Code. So passen Warenkorb, Bestellung und Lager
auch zusammen, wenn sie von verschiedenen Personen gebaut werden.

## Allgemein

- Alle Pfade beginnen mit `/api/...`. Von aussen gehen Requests **nur über das Gateway** (`localhost:8080`).
- JSON, Geldbeträge als Zahl mit zwei Nachkommastellen (`19.90`), im Code `BigDecimal`.
- Fehler kommen als Spring-Standardantwort (`ProblemDetail`) mit passendem Statuscode.

## Login und Benutzer-ID

- `account-service` gibt beim Login ein **JWT** aus (HS256, Secret `JWT_SECRET` aus `.env`, gültig 1 Stunde).
  - `sub` = Benutzer-ID (Zahl, z. B. `"42"`), `email` = E-Mail
- Das **Gateway** prüft das JWT:
  - öffentlich: `/api/auth/**`, `GET /api/products/**`
  - alles andere ohne gültiges Token → **401**
- Das Gateway **entfernt** einen mitgeschickten Header `X-User-Id` und setzt ihn neu aus dem Token:
  `X-User-Id: 42`. Die Services lesen die Benutzer-ID **nur** aus diesem Header, nie aus dem Body.
- Gehört eine Ressource einem anderen Benutzer (z. B. fremde Bestellung), antwortet der Service mit **404**.

## Endpunkte

### account-service
| Methode und Pfad | Body | Erfolg | Fehler |
|---|---|---|---|
| `POST /api/auth/register` | `{"email","password"}` | 201 `{"id","email"}` | 400 ungültige E-Mail oder Passwort < 8 Zeichen, 409 E-Mail existiert |
| `POST /api/auth/login` | `{"email","password"}` | 200 `{"token"}` | 401 falsche Angaben |

### inventory-service (Produkte und Lager)
| Methode und Pfad | Erfolg | Fehler |
|---|---|---|
| `GET /api/products` | 200 `[{"id","name","description","price","stock"}]` | – |
| `GET /api/products/{id}` | 200 `{"id","name","description","price","stock"}` | 404 |
| `PUT /api/products/{id}/stock` `{"quantity": 5}` (Restock, erhöht den Bestand) | 200 Produkt | 400 Menge ≤ 0, 404 |
| `GET /api/inventory/reservations/{orderId}` | 200 `{"orderId","items":[{"productId","quantity"}]}` | 404 |

Der Warenkorb prüft den Bestand über `GET /api/products/{id}` (Feign), es gibt keinen eigenen Endpunkt dafür.

### cart-service
| Methode und Pfad | Body | Erfolg | Fehler |
|---|---|---|---|
| `GET /api/cart` | – | 200 Cart (leer, wenn noch nichts drin ist) | – |
| `POST /api/cart/items` | `{"productId","quantity"}` | 200 Cart | 400 Menge ≤ 0, 404 Produkt unbekannt, 409 zu wenig Bestand, 503 Lager nicht erreichbar (Fallback) |
| `DELETE /api/cart/items/{productId}` | – | 200 Cart | 404 nicht im Warenkorb |

Gleiches Produkt nochmal hinzufügen erhöht die Menge. Der Preis wird beim Hinzufügen übernommen (Snapshot).

**Cart (JSON)**, das liest auch der `order-service` per Feign:
```json
{
  "userId": 42,
  "items": [
    { "productId": 1, "name": "Tasse", "unitPrice": 19.90, "quantity": 2, "lineTotal": 39.80 }
  ],
  "total": 39.80
}
```

### order-service
| Methode und Pfad | Erfolg | Fehler |
|---|---|---|
| `POST /api/orders` (kein Body, nimmt den Warenkorb) | 201 Order | 400 Warenkorb leer, 503 Warenkorb nicht erreichbar (Fallback, nichts gespeichert) |
| `GET /api/orders` | 200 `[Order]` (nur eigene) | – |
| `GET /api/orders/{id}` | 200 Order | 404 (auch bei fremder Bestellung) |

**Order (JSON)**:
```json
{
  "id": 7,
  "status": "PENDING",
  "items": [ { "productId": 1, "name": "Tasse", "unitPrice": 19.90, "quantity": 2 } ],
  "total": 39.80,
  "createdAt": "2026-12-22T10:15:30Z"
}
```
Status: `PENDING` → `CONFIRMED` oder `REJECTED`. Ein anderer Wechsel ist nicht erlaubt.

### wishlist-service
| Methode und Pfad | Body | Erfolg | Fehler |
|---|---|---|---|
| `GET /api/wishlist` | – | 200 `[{"productId","addedAt"}]` | – |
| `POST /api/wishlist/items` | `{"productId"}` | 201 | 409 schon auf der Merkliste |
| `DELETE /api/wishlist/items/{productId}` | – | 204 | 404 |

«In den Warenkorb legen» macht das Frontend: `POST /api/cart/items`, danach `DELETE /api/wishlist/items/{id}`.

## Kafka

Alle Topics haben eine Partition. Der Key ist immer die `orderId` (als Text).

| Topic | Producer | Consumer | Inhalt |
|---|---|---|---|
| `order-created` | order-service | inventory-service | `{"orderId": 7, "userId": 42, "items": [{"productId": 1, "quantity": 2}]}` |
| `stock-reserved` | inventory-service | order-service, cart-service | `{"orderId": 7, "userId": 42}` |
| `stock-rejected` | inventory-service | order-service | `{"orderId": 7, "userId": 42, "reason": "not enough stock for product 1"}` |

Regeln:
- Das Lager reserviert **alle Positionen oder keine** (eine Transaktion).
- Kommt dieselbe `orderId` zweimal, wird der Bestand nicht zweimal reduziert (bereits verarbeitete Bestellungen
  werden in der Reservationstabelle erkannt).
- `order-service`: `stock-reserved` → `CONFIRMED`, `stock-rejected` → `REJECTED`.
- `cart-service`: `stock-reserved` → Warenkorb des Benutzers leeren.

## Tabellen (Hibernate)

| Service | Tabellen |
|---|---|
| account | `accounts(id, email UNIQUE, password_hash)` |
| inventory | `products(id, name, description, price, stock)`, `reservations(order_id, product_id, quantity)` |
| cart | `cart_items(user_id, product_id, name, unit_price, quantity)` |
| order | `orders(id, user_id, status, total, created_at)`, `order_items(order_id, product_id, name, unit_price, quantity)` |
| wishlist | `wishlist_items(user_id, product_id, added_at)`, UNIQUE (user_id, product_id) |
