# ShopLite — Spring Boot microservices e-commerce

A small but complete shop: browse products, add to cart, place an order, pay on a mock
payment gateway, and watch the order flip to **Paid**, all across independent services that talk
over HTTP (OpenFeign) and Kafka.

**Stack:** Java 21+, Spring Boot 3.5, Spring Cloud 2025.0 (Eureka, Gateway, OpenFeign), Spring Kafka,
Spring Data JPA + H2, React 18 + Vite 5.

---

## Architecture

```mermaid
flowchart TB
    UI["React storefront<br/>frontend · :5173"]
    GW["API Gateway<br/>api-gateway · :8080"]
    EU["Eureka discovery<br/>discovery-server · :8761"]

    subgraph Services
        PS["product-service · :8081<br/>catalogue · H2"]
        IS["inventory-service · :8082<br/>stock · H2"]
        OS["order-service · :8083<br/>orders · H2"]
        PAY["payment-service · :8084<br/>DemoPay gateway · H2"]
    end

    K[("Kafka · :9092<br/>order-events<br/>payment-events")]

    UI -- "/api/* (Vite proxy)" --> GW
    GW -. "service lookup" .-> EU
    GW --> PS & IS & OS & PAY
    OS -- "Feign: price lookup" --> PS
    OS -- "Feign: reserve / release stock" --> IS
    OS -- "ORDER_PLACED / ORDER_CANCELLED" --> K
    K -- "ORDER_* events" --> PAY
    PAY -- "PAYMENT_COMPLETED" --> K
    K -- "PAYMENT_COMPLETED" --> OS
```

| Module | Port | Responsibility |
|---|---|---|
| `discovery-server` | 8761 | Eureka registry; services find each other by name, not host:port |
| `api-gateway` | 8080 | Single entry point; routes `/api/{products,inventory,orders,payments}/**` |
| `product-service` | 8081 | Product catalogue (CRUD) with categories and photo URLs |
| `inventory-service` | 8082 | Stock levels; all-or-nothing reserve/release with row locks |
| `order-service` | 8083 | Places orders: prices from product-service, reserves stock, publishes events |
| `payment-service` | 8084 | Opens a payment per order (from Kafka), charges via the demo gateway, publishes result |
| `kafka-broker` | 9092 | **Dev only**: in-process Kafka for machines without Docker |
| `frontend` | 5173 | React storefront |

Each service owns its own in-memory H2 database (database-per-service); data resets on restart.

### Communication styles

- **Synchronous (OpenFeign over HTTP):** order-service needs an answer before it can continue (product prices,
  "is there stock?"), so it calls product-service and inventory-service directly. Services are resolved through
  Eureka (`lb://service-name`).
- **Asynchronous (Kafka):** order-service and payment-service never call each other. They exchange events, so
  either can be down briefly without blocking the other.

---

## Order → payment flow

```mermaid
sequenceDiagram
    autonumber
    actor C as Customer (React)
    participant O as order-service
    participant P as product-service
    participant I as inventory-service
    participant K as Kafka
    participant PAY as payment-service

    C->>O: POST /api/orders (cart + delivery details)
    O->>P: GET /api/products/sku/{sku} (price, name)
    O->>I: POST /api/inventory/reserve (all lines)
    I-->>O: 204 reserved  (409 if any line is short)
    O->>O: save order PENDING_PAYMENT
    O->>K: ORDER_PLACED → order-events
    O-->>C: 201 order
    K->>PAY: ORDER_PLACED
    PAY->>PAY: open PENDING payment (amount from event)
    C->>PAY: GET /api/payments/order/{id} (polls until ready)
    C->>PAY: POST /api/payments/{id}/pay (card)
    alt card approved
        PAY->>K: PAYMENT_COMPLETED → payment-events
        PAY-->>C: 200 SUCCEEDED
        K->>O: PAYMENT_COMPLETED
        O->>O: order → PAID
    else card declined
        PAY-->>C: 402 reason (payment stays PENDING, retry allowed)
    end
```

**Cancel** (`POST /api/orders/{id}/cancel`, unpaid orders only): stock is released and **`ORDER_CANCELLED`**
is published, so payment-service voids the pending payment.

**Failure handling:**
- If saving the order or publishing `ORDER_PLACED` fails, the reserved stock is released (compensation).
- Kafka listeners are idempotent, so a redelivered event is harmless.
- `@Version` optimistic locking stops a double-click on "Pay" from charging twice, and stops a cancel and a
  payment from both winning.
- Amounts always come from the server-side event, never from the browser.

### Test cards (any future expiry, any CVV)

| Card | Result |
|---|---|
| `4242 4242 4242 4242` | Approved |
| `4000 0000 0000 0002` | Declined |
| `4000 0000 0000 9995` | Insufficient funds |
| `4000 0000 0000 0069` | Expired card |
| any other Luhn-valid number | Approved |

Only the last 4 digits and brand are stored; the full number and CVV are never persisted or logged.

---

## Project structure

Every Spring Boot service uses the same layering: **controller → service → repository → model**, plus DTOs
for the API and a `GlobalExceptionHandler` that returns RFC 7807 `ProblemDetail` errors.

```
ecommerce-microservices/
├── pom.xml                      Parent Maven build (Spring Boot 3.5, Spring Cloud 2025.0, all modules)
├── docker-compose.yml           Real Kafka in Docker (alternative to kafka-broker)
├── start-all.ps1                Starts Kafka → Eureka → services → gateway → frontend (Windows)
├── README.md
│
├── discovery-server/            Eureka registry (:8761)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/ecommerce/discovery/DiscoveryServerApplication.java
│       └── resources/application.yml
│
├── api-gateway/                 Single entry point (:8080)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/ecommerce/gateway/ApiGatewayApplication.java
│       └── resources/application.yml          Route table (lb://product-service, ...)
│
├── kafka-broker/                Dev-only embedded Kafka on :9092
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/ecommerce/kafka/KafkaBrokerApplication.java
│       └── resources/application.yml
│
├── product-service/             (:8081)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/ecommerce/product/
│       │   ├── ProductServiceApplication.java
│       │   ├── controller/ProductController.java        CRUD + GET /sku/{sku}
│       │   ├── service/ProductService.java
│       │   ├── model/Product.java                       JPA entity (category, imageUrl)
│       │   ├── repository/ProductRepository.java
│       │   ├── dto/ProductRequest.java, ProductResponse.java
│       │   ├── exception/ProductNotFoundException.java, DuplicateSkuException.java,
│       │   │             GlobalExceptionHandler.java
│       │   └── config/SampleDataLoader.java             Seeds 16 products (electronics + apparel)
│       └── resources/application.yml
│
├── inventory-service/           (:8082)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/ecommerce/inventory/
│       │   ├── InventoryServiceApplication.java
│       │   ├── controller/InventoryController.java      GET/PUT stock, POST /reserve, /release
│       │   ├── service/InventoryService.java            All-or-nothing reservation
│       │   ├── model/InventoryItem.java
│       │   ├── repository/InventoryRepository.java      Pessimistic row locks
│       │   ├── dto/StockItem.java, StockRequest.java, StockLevel.java
│       │   ├── exception/InsufficientStockException.java, SkuNotFoundException.java,
│       │   │             GlobalExceptionHandler.java
│       │   └── config/SampleDataLoader.java             Seeds stock (AIRPODS-PRO = 0)
│       └── resources/application.yml
│
├── order-service/               (:8083)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/example/ecommerce/order/
│       │   ├── OrderServiceApplication.java             @EnableFeignClients
│       │   ├── controller/OrderController.java          POST, GET, POST /{id}/cancel
│       │   ├── service/OrderService.java                Places/cancels orders, compensation
│       │   ├── client/ProductClient.java                Feign → product-service
│       │   ├── client/InventoryClient.java              Feign → inventory-service
│       │   ├── event/OrderEventPublisher.java           → order-events
│       │   ├── event/PaymentEventListener.java          ← payment-events (marks PAID)
│       │   ├── event/OrderEvent.java, PaymentEvent.java, KafkaTopics.java
│       │   ├── model/Order.java, OrderLine.java, OrderStatus.java
│       │   ├── repository/OrderRepository.java
│       │   ├── dto/OrderRequest.java, OrderResponse.java
│       │   └── exception/OrderException.java, GlobalExceptionHandler.java
│       ├── main/resources/application.yml               Kafka + Feign config
│       └── test/java/.../service/OrderServiceTest.java  8 unit tests
│
├── payment-service/             (:8084)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/example/ecommerce/payment/
│       │   ├── PaymentServiceApplication.java
│       │   ├── controller/PaymentController.java        GET by order, POST /{id}/pay
│       │   ├── service/PaymentService.java              Open / charge / cancel, publishes result
│       │   ├── gateway/DemoPaymentGateway.java          Fake processor: test cards, Luhn, expiry
│       │   ├── gateway/CardDetails.java, ChargeResult.java
│       │   ├── event/OrderEventListener.java            ← order-events
│       │   ├── event/OrderEvent.java, PaymentEvent.java, KafkaTopics.java
│       │   ├── model/Payment.java, PaymentStatus.java
│       │   ├── repository/PaymentRepository.java
│       │   ├── dto/PaymentResponse.java
│       │   └── exception/PaymentException.java, GlobalExceptionHandler.java
│       ├── main/resources/application.yml
│       └── test/java/.../gateway/DemoPaymentGatewayTest.java   5 unit tests
│
└── frontend/                    React storefront (:5173)
    ├── index.html
    ├── public/products/*.webp              12 apparel product photos
    ├── package.json, package-lock.json
    ├── vite.config.js                       Proxies /api/* to the gateway
    └── src/
        ├── main.jsx                         Entry point
        ├── App.jsx                          Header + page routes
        ├── api.js                           fetch wrapper, error handling, INR formatting
        ├── cart.jsx                         Cart state (saved in localStorage)
        ├── components.jsx                   StatusPill, ProductArt (photo or tile), Alert, Spinner
        ├── styles.css                       Light/dark theme
        └── pages/
            ├── Shop.jsx                     Product grid, category filter, live stock
            ├── Cart.jsx                     Cart + delivery details → place order
            ├── Payment.jsx                  DemoPay checkout page
            ├── OrderDetail.jsx              Confirmation, waits for PAID
            └── Orders.jsx                   Order history
```

---

## Running it

Prerequisites: JDK 21+, Maven 3.9+, Node 18+.

```powershell
mvn package -DskipTests
cd frontend; npm install; cd ..
.\start-all.ps1              # in-process Kafka (no Docker needed)
.\start-all.ps1 -DockerKafka # or real Kafka via docker compose (Docker Desktop running)
```

Then open **http://localhost:5173** (Eureka dashboard: http://localhost:8761). Services need 30–60 s after
startup to register with Eureka; until then the gateway answers 503.

**Manual start order:**
1. Kafka: `java -jar kafka-broker/target/kafka-broker-0.0.1-SNAPSHOT.jar` **or** `docker compose up -d kafka`
2. `discovery-server`
3. `product-service`, `inventory-service`, `order-service`, `payment-service`, `api-gateway`
   (each: `java -jar <module>/target/<module>-0.0.1-SNAPSHOT.jar`)
4. `cd frontend && npm run dev`

Seed data: 16 products in four categories (Electronics, Men's Wear, Women's Wear, Footwear).
Apparel items have real product photos; the shop has category filter buttons.
`AIRPODS-PRO` and `SHOES-GOLDEN` start with 0 stock and `GOWN-BLACK` with 2, so you can see the
out-of-stock and low-stock states.

Product photos are from the [DummyJSON](https://dummyjson.com) demo catalogue and are stored in
`frontend/public/products/`. To add a product with a photo, put the image there and set
`imageUrl: "/products/<file>"` (any full https URL works too).

Run the tests: `mvn test`

---

## API cheat-sheet (through the gateway)

```bash
curl localhost:8080/api/products
curl localhost:8080/api/inventory
curl -X POST localhost:8080/api/orders -H 'Content-Type: application/json' -d '{
  "customerName":"Asha","customerEmail":"asha@example.com","shippingAddress":"12 MG Road, Pune",
  "items":[{"skuCode":"IPHONE-15","quantity":1},{"skuCode":"USB-C-CABLE","quantity":2}]}'
curl localhost:8080/api/payments/order/1
curl -X POST localhost:8080/api/payments/1/pay -H 'Content-Type: application/json' -d '{
  "cardholderName":"Asha","cardNumber":"4242 4242 4242 4242","expiryMonth":12,"expiryYear":2030,"cvv":"123"}'
curl localhost:8080/api/orders/1
curl -X POST localhost:8080/api/orders/1/cancel
```

| Status | Meaning |
|---|---|
| 404 | Unknown SKU / order / payment |
| 409 | Out of stock, or order/payment in the wrong state (already paid, cancelled) |
| 402 | Card declined (retry allowed) |
| 503 | A downstream service or Kafka is unavailable |

---

## Known simplifications (it's a demo)

- **No auth**: `/api/orders` lists everyone's orders.
- **No transactional outbox**: an event is sent right after the DB write. If Kafka is down at that moment,
  order placement is rolled back; a paid-but-unpublished payment is only logged. An outbox table would
  guarantee delivery.
- No refunds, so paid orders can't be cancelled. A payment that lands on an order cancelled at the same
  instant is logged as "needs a refund".
- H2 in-memory databases: restarting one service resets its IDs while the others keep theirs, so restart
  everything together.
