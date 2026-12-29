# Online Garage

A web shop for a second-hand clothing store that used to sell through Instagram messages. Every piece is unique, so the shop reserves it for 15 minutes while the buyer decides.

University project for *Systems Analysis and Design* (Анализа и дизајн на информациски системи), FINKI, Skopje, by Angela Cvetkovska (233039).

![Cart and recommendation, web and phone](docs/shop.png)
![Delivery and payment, web and phone](docs/checkout.png)

## What it does

- **Catalog** with filters by category, size and price. Reserved pieces stay visible and marked.
- **Cart with a reservation:** 15 minutes, enforced in the database, so two buyers can never buy the same piece.
- **Recommendation "Заокружи го изгледот":** up to 3 available pieces in the buyer's size, one per category, that are not in the cart yet. Rules in SQL, no machine learning.
- **Checkout** as a guest or with an account, by card or cash on delivery. Free delivery from 1,000 den., otherwise 150 den.
- **Personal loyalty code** for buyers from the Instagram period: 10%, one use, from 600 den.
- **Tracking** by order number and e-mail, and cancelling before the courier takes the package.
- **Admin panel:** orders and shipments, pieces, discount codes and reports for the business goals.

![Reports](docs/reports.png)

## Technology

| Part | Technology | Hosting |
|---|---|---|
| `frontend/` | Next.js (App Router), TypeScript | Vercel |
| `backend/` | Java 21, Spring Boot 3, Spring Data JPA, Spring Security, Flyway | Render (Docker) |
| Database | PostgreSQL | Neon |

The browser talks only to Next.js, which forwards `/api/*` to Spring Boot. Login is a signed token in an httpOnly cookie.

## Run it on your computer

You need Docker, Java 21, Maven and Node 20.9 or newer.

```bash
docker compose up -d                 # PostgreSQL on port 5432

cd backend                           # http://localhost:8080
export DATABASE_URL=postgresql://garage:garage@localhost:5432/online_garage
export JWT_SECRET=any-text-with-at-least-32-characters
export DEMO_BUYER_PASSWORD=choose-one ADMIN_PASSWORD=choose-one SECURE_COOKIES=false
mvn spring-boot:run

cd frontend                          # http://localhost:3000, in a second terminal
npm install
npm run dev
```

The demo data is created on the first start. Demo accounts: `marija@example.com` (buyer) and `admin@onlinegarage.example` (manager), with the passwords from the environment variables.

Tests (20 integration tests against a real PostgreSQL): `cd backend && mvn test`

## From the homework to the code

| Homework 2 | Code |
|---|---|
| КОРИСНИК, ПАРЧЕ, КОШНИЧКА, СТАВКА_КОШНИЧКА | `User`, `Piece`, `Cart`, `CartItem` |
| НАРАЧКА, СТАВКА_НАРАЧКА, ПЛАЌАЊЕ, ПРАТКА, ПОПУСТ | `Order`, `OrderItem`, `Payment`, `Shipment`, `Discount` |
| НарачкаСервис, ПрепоракаСервис, ДоставаСервис, ИзвестувањеСервис | `OrderService`, `RecommendationService`, `DeliveryService`, `NotificationService` |
| State diagram of ПРАТКА | `DeliveryService.next` |
| Reservation and expiry (3.1, 3.4) | `CartService` |
| Reports (8.3) | `ReportService` |

## Simulated or not included

- **CPay, the courier and Brevo e-mails are simulated.** No money is charged and no card data is ever entered. A real CPay client can replace `CardGateway.SimulatedCPay`.
- Login with Google/Facebook and the import from Instagram are not in this version.
- All people and orders are invented. The clothes come from the shop's own Instagram posts; some sizes and prices are invented.
- The source of visits is measured with Google Analytics if `NEXT_PUBLIC_GA_ID` is set and the visitor agrees.
