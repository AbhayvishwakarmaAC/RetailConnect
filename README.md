# RetailConnect

Spring Boot 3.5.16, Java 21, MySQL, Thymeleaf, Spring Security with JWT, Razorpay.

## Verification status
- Done: syntax check of all Java files; JDK-only checks of distance, HMAC signature, image resize/type detection and order transitions.
- NOT done: Maven build, `mvn test`, application start, database, pages, Razorpay. Dependencies could not be downloaded where this was built. Run `./mvnw clean test` first.

## Setup
1. Install JDK 21 and MySQL 8. Back up any existing `retail_connect` database. The database is created automatically.
2. Set environment variables (see `.env.example`). In Eclipse/STS use Run Configuration > Environment.
   - `DB_PASSWORD` (and `DB_USERNAME` if not root). Change the old password that was committed in source.
   - `JWT_SECRET`: `openssl rand -base64 48`
   - `ADMIN_EMAIL`, `ADMIN_PASSWORD` (8+ characters): creates the first admin if none exists.
3. `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`), then open http://localhost:8080

Tables are created by Hibernate (`ddl-auto=update`), so no schema script is needed. Upgrading an existing database: run `db/upgrade_existing_db.sql` once.
New database: add categories in Admin > Categories, or run `db/seed_categories.sql` after the first start.
On start, any plain-text passwords are BCrypt-hashed.

## Razorpay test mode
Razorpay Dashboard > Test Mode > API Keys > generate. Set `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET`.
Without keys only Cash on Delivery is offered. Use Razorpay's documented test cards/UPI.

## How images are stored
All images are BLOBs in `stored_image`. Product, shop and delivery photos (JPG/PNG, max 5 MB) are resized to
1600px and saved as 85% JPEG with a 320px thumbnail (`ImageUtil`, JDK `javax.imageio`).
Complaint images (JPG/PNG/WEBP) are stored unchanged. Images are served from `/images/**` with access checks.

## Order and payment flow
COD: PENDING, stock reduced at checkout. Online: AWAITING_PAYMENT, stock reduced after signature verification.
Then ACCEPTED > PREPARING > READY_FOR_DELIVERY > DISPATCHED > DELIVERED (photo required to dispatch).
Reject/cancel restores stock and refunds paid orders; a failed refund can be retried by the admin.

## Manual test checklist
1. Register a shopkeeper with coordinates; approve as admin; log in as the shopkeeper, set radius and fee, add a product with an image.
2. Register a customer; save nearby coordinates; add to cart; try a quantity above stock.
3. Order by COD; accept, prepare; try dispatch without a photo (must fail); upload and deliver.
4. Raise a complaint; reply as admin to the shopkeeper; reply as shopkeeper; resolve and close.
5. Pay online with a test card; reject that order and check the refund.
6. Log out, press Back and reload: you should be sent to login. Open `/admin/dashboard` as a customer: 403.

## Features
Roles (admin, customer, shopkeeper), approval workflow, product CRUD and stock, search, category filter,
price sort, pagination, location-based discovery (Haversine), cart, checkout, order tracking and history,
cancellation, delivery photo, Razorpay and COD, payment/refund history, complaints with history,
sales summary, admin dashboard, JWT cookie login, logout that revokes tokens, per-shop delivery fee, admin-managed categories.
CSRF protection is disabled (the login cookie is SameSite=Lax).

## Limitations
- One cart and order holds products from one shop.
- Location is entered as coordinates or taken from GPS; there is no address-to-coordinates lookup.
- No Razorpay webhook: if the browser closes after paying and before returning, check the Razorpay dashboard.
- Online orders left unpaid stay AWAITING_PAYMENT until the customer cancels.
- Phone photos with EXIF rotation may appear sideways after compression.
- Editing a product sets stock to the number typed, even if a sale happened while the form was open.
- Complaint list is not paginated; admin activity history is per complaint.
- No login rate limiting, email notifications or password reset.
- Spring Boot 3.5 open-source support ended on 30 June 2026 (kept because 3.x was required).
- New services are concrete classes in `service.impl` (no extra interfaces).
