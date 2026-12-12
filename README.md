# StockPulse — Inventory Management System

StockPulse is a full-stack web-based Inventory Management System built with **Java 21**, **Jakarta Servlets (Tomcat 10.1)**, **JDBC**, **MySQL**, and a responsive **HTML5 / CSS3 / Vanilla JavaScript** frontend. It tracks product catalog data, processes transactional Stock IN and Stock OUT movements, and automatically triggers Low Stock and Out of Stock notifications based on configurable thresholds.

---

## 1. Project Overview

StockPulse helps operations and warehouse teams maintain accurate inventory counts and react immediately before stockouts occur:

- **In Stock (`quantity > threshold`)**: Healthy inventory level.
- **Low Stock (`0 < quantity <= threshold`)**: Automatically generates a `LOW_STOCK` warning notification.
- **Out of Stock (`quantity == 0`)**: Automatically generates an `OUT_OF_STOCK` alert notification.

Notifications are generated strictly on product creation and stock/threshold state transitions, preventing duplicate alert spam when refreshing the dashboard while ensuring fresh alerts appear if an item is restocked and later drops below threshold again.

---

## 2. Key Features

- **Dashboard Overview**: Live SQL-aggregated KPI cards (Total Products, Total Stock Units, Low Stock, Out of Stock, Total Inventory Value), Chart.js inventory distribution chart, recent products, alert lists, and recent stock movements.
- **Product Management (CRUD)**: Add, view details, edit, delete, search by name/SKU, filter by category and stock status, and sort by name, price, or quantity. Enforces unique SKUs and non-negative values.
- **Stock Management (IN / OUT)**: Transactional Stock IN and Stock OUT using `SELECT ... FOR UPDATE` row locking to prevent race conditions and negative stock.
- **Automatic Notifications**: Persistent MySQL alerts with unread counter badges in the sidebar and top navigation bar, filterable by All / Unread / Read, with individual and bulk "Mark as Read" actions.
- **Stock History**: Full chronological audit log displaying previous quantity, changed quantity, new quantity, and timestamp.
- **Inventory Reports**: Category valuation table, category value chart, low-stock report, out-of-stock report, and movement totals.

---

## 3. Technologies Used

| Layer | Technology |
| :--- | :--- |
| Frontend | HTML5, CSS3, Vanilla JavaScript (Fetch API), Chart.js (CDN) |
| Backend | Core Java 21, Jakarta Servlet API 6.0, JDBC |
| JSON Processing | Jackson Databind 2.17 |
| Database | MySQL 8.x (MySQL Connector/J 8.4) |
| Application Server | Apache Tomcat 10.1 |
| Build Tool | Apache Maven (WAR packaging) |
| Containerization & Cloud | Docker (Multi-stage build), GitHub, Render, Cloud MySQL |

> **Note:** Built purely with Java Servlets, JDBC, and Vanilla JS without Spring, Hibernate, React, Angular, or Node.js.

---

## 4. MVC Architecture

```text
StockPulse/
├── src/main/java/com/stockpulse/
│   ├── controller/     # Jakarta Servlets (/api/products, /api/stock, /api/dashboard, /api/notifications)
│   ├── service/        # Business validation, transactional stock updates, threshold alert transitions
│   ├── dao/            # PreparedStatement JDBC queries & row locking
│   ├── model/          # Product, Notification, StockMovement POJOs
│   └── util/           # DBConnection (env-based JDBC), JsonUtil (Jackson helper)
├── src/main/webapp/    # Responsive HTML pages, CSS, Vanilla JS, WEB-INF/web.xml
├── database/           # stockpulse.sql schema & sample seed data
├── pom.xml             # Maven WAR build configuration
├── Dockerfile          # Multi-stage Maven + Tomcat 10.1 production image
└── README.md
```

---

## 5. Database Setup

Run [`database/stockpulse.sql`](database/stockpulse.sql) against your MySQL instance using MySQL CLI or MySQL Workbench:

```bash
mysql -u root -p < database/stockpulse.sql
```

This creates the `stockpulse` database with three tables:
1. `products` (`id`, `name`, `sku` UNIQUE, `category`, `description`, `price`, `quantity`, `threshold`, `created_at`, `updated_at`)
2. `notifications` (`id`, `product_id` FK, `message`, `notification_type`, `is_read`, `created_at`)
3. `stock_movements` (`id`, `product_id` FK, `movement_type`, `quantity`, `previous_quantity`, `new_quantity`, `created_at`)

---

## 6. Local Execution Guide

### Prerequisites
1. **Install JDK 21**: Download and install Eclipse Temurin or Oracle JDK 21, and set `JAVA_HOME`.
2. **Install MySQL 8+**: Install MySQL Server and start the MySQL service.
3. **Install MySQL Workbench** (optional GUI): Connect to `localhost:3306` and execute `database/stockpulse.sql`.
4. **Install Apache Tomcat 10.1**: Download Tomcat 10.1.x (Jakarta EE 10 compatible).
5. **Configure Maven**: Install Apache Maven 3.9+ and add `bin` to `PATH`.

### Configure Environment Variables
Set the database environment variables before starting Tomcat (for example in `setenv.bat` / `setenv.sh` inside Tomcat's `bin/` directory, or in your terminal):

**Windows (PowerShell):**
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/stockpulse?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```

**Linux / macOS:**
```bash
export DB_URL="jdbc:mysql://localhost:3306/stockpulse?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
```

### Build & Deploy Locally
1. Build the WAR file:
   ```bash
   mvn clean package
   ```
   This produces `target/StockPulse.war`.
2. Copy `target/StockPulse.war` into `<TOMCAT_HOME>/webapps/`.
3. Start Tomcat:
   - Windows: `<TOMCAT_HOME>\bin\startup.bat`
   - Linux/macOS: `<TOMCAT_HOME>/bin/startup.sh`
4. Open in browser:
   ```text
   http://localhost:8080/StockPulse/
   ```

---

## 7. API Endpoints

All endpoints return JSON (`application/json; charset=UTF-8`).

### Products (`/api/products`)
- `GET /api/products` — List all products (supports `?search=`, `?category=`, `?status=IN_STOCK|LOW_STOCK|OUT_OF_STOCK`, `?sortBy=name|price|quantity`, `?sortDir=asc|desc`).
- `GET /api/products?id=1` — Fetch a single product by ID.
- `POST /api/products` — Create a product:
  ```json
  {
    "name": "Laptop",
    "sku": "LAP001",
    "category": "Electronics",
    "description": "Business Laptop",
    "price": 45000,
    "quantity": 5,
    "threshold": 10
  }
  ```
- `PUT /api/products?id=1` — Update an existing product.
- `DELETE /api/products?id=1` — Delete a product.

### Stock Management (`/api/stock`)
- `GET /api/stock` — Retrieve all stock movements (optional `?productId=1`).
- `POST /api/stock` — Process Stock IN or Stock OUT:
  ```json
  {
    "productId": 1,
    "movementType": "OUT",
    "quantity": 2
  }
  ```
  Success response:
  ```json
  {
    "success": true,
    "message": "Stock updated successfully",
    "data": { ... }
  }
  ```

### Dashboard & Reports (`/api/dashboard`)
- `GET /api/dashboard` — Returns KPI metrics (`totalProducts`, `totalStockUnits`, `lowStockCount`, `outOfStockCount`, `inStockCount`, `totalInventoryValue`, `unreadNotificationCount`), recent products, low-stock/out-of-stock lists, recent movements, category summary, and movement summary.

### Notifications (`/api/notifications`)
- `GET /api/notifications` — List notifications (`?filter=all|unread|read`) and `unreadCount`.
- `PUT /api/notifications?id=1` — Mark a single notification as read.
- `PUT /api/notifications?action=markAllRead` — Mark all unread notifications as read.

---

## 8. Docker Build & Execution

The multi-stage `Dockerfile` compiles the Maven WAR and deploys it as `ROOT.war` on Tomcat 10.1 (Java 21).

```bash
# Build the Docker image
docker build -t stockpulse:latest .

# Run container connecting to a MySQL server
docker run -d -p 8080:8080 \
  -e PORT=8080 \
  -e DB_URL="jdbc:mysql://<MYSQL_HOST>:3306/stockpulse?useSSL=true&serverTimezone=UTC" \
  -e DB_USERNAME="<DB_USER>" \
  -e DB_PASSWORD="<DB_PASSWORD>" \
  --name stockpulse-app \
  stockpulse:latest
```

Access at `http://localhost:8080/`.

---

## 9. GitHub & Render Deployment

### Push to GitHub
```bash
git init
git add .
git commit -m "Initial commit: StockPulse Inventory Management System"
git branch -M main
git remote add origin https://github.com/<your-username>/StockPulse.git
git push -u origin main
```
*(Never commit `.env` or production database credentials; `.gitignore` excludes them.)*

### Cloud MySQL Setup
Provision a managed cloud MySQL database (e.g., **Aiven for MySQL**, **Railway MySQL**, **Clever Cloud**, or **PlanetScale/AWS RDS**) and import `database/stockpulse.sql`.

### Deploy on Render (Docker Web Service)
1. Log in to [Render](https://render.com) and click **New + -> Web Service**.
2. Connect your GitHub `StockPulse` repository.
3. Choose **Docker** as the Runtime (Render automatically detects the `Dockerfile`).
4. Add the following **Environment Variables** in Render's dashboard:
   - `DB_URL`: `jdbc:mysql://<cloud-mysql-host>:<port>/stockpulse?useSSL=true&requireSsl=true&serverTimezone=UTC` (or `useSSL=false` depending on your provider's TLS configuration)
   - `DB_USERNAME`: `<your-cloud-db-username>`
   - `DB_PASSWORD`: `<your-cloud-db-password>`
   - *(Render automatically injects `PORT`; `Dockerfile` binds Tomcat to `$PORT`.)*
5. Click **Create Web Service**.
6. Once deployed, open the generated `https://<your-app>.onrender.com` URL and verify Dashboard, Products, Stock IN/OUT, Notifications, History, and Reports.

---

## 10. Verification Scenarios

1. Add `Laptop` (`qty: 25`, `threshold: 10`) -> Status shows `IN STOCK`, no alert generated.
2. Add `Mouse` (`qty: 5`, `threshold: 10`) -> Status shows `LOW STOCK`, generates `LOW_STOCK` notification.
3. Add `Keyboard` (`qty: 0`, `threshold: 10`) -> Status shows `OUT OF STOCK`, generates `OUT_OF_STOCK` notification.
4. Stock IN `+10` to `Mouse` -> Quantity becomes `15`, status updates to `IN STOCK`.
5. Stock OUT `-20` from `Laptop` -> Quantity becomes `5`, generates `LOW_STOCK` notification.
6. Stock OUT `-5` from `Laptop` -> Quantity becomes `0`, generates `OUT_OF_STOCK` notification.
7. Stock OUT exceeding available units -> Rejected with HTTP 400 and prevents negative stock.
8. Add duplicate SKU -> Rejected with HTTP 409 validation error.
9. Mark notification as read -> Unread count badge decreases immediately.
10. Refresh Dashboard -> Data persists from MySQL without creating duplicate notifications.
