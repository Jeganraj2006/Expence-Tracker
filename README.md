# Smart Expense Tracker

A full-stack expense tracker. Record income and expenses, organise them into categories, and see where your money goes through monthly summaries, category reports and spending insights.

**Stack:** Java 17 · Spring Boot 3 · Spring Security + JWT · Spring Data JPA · PostgreSQL · React (Vite) · REST APIs

## Features

- Register / log in with JWT-based authentication (BCrypt password hashing)
- Income and expense transactions with category, date and description
- Filtering (type, category, date range, text search) with pagination
- Monthly summary, yearly income-vs-expense trend and category-wise report
- Spending insights: financial stress score, spending profile (Conservative / Balanced / Aggressive) and a savings-goal optimizer that suggests which categories to trim
- Input validation and a consistent JSON error format on every endpoint
- Each user only ever sees their own data

The insights come from the earlier *Smart Spending Analysis* project (Python/Streamlit). Its expense heads, mandatory vs discretionary split, `0.65 × mandatory + 0.35 × discretionary` stress score and elasticity-weighted greedy savings optimizer are ported to Java in `InsightService`.

## Project structure

```
smart-expense-tracker/
├── backend/                 Spring Boot API
│   └── src/main/java/com/smartexpense/
│       ├── controller/      REST endpoints (thin)
│       ├── service/         business logic
│       ├── repository/      Spring Data JPA + JPQL queries
│       ├── entity/          User, Category, Transaction
│       ├── dto/             request/response records
│       ├── security/        JWT service, filter, current-user helper
│       ├── config/          Spring Security + CORS
│       └── exception/       custom exceptions + global handler
├── frontend/                React app (Vite)
├── database/schema.sql      reference schema (tables are auto-created by the backend)
```

## Run it locally

You need Java 17+, Maven, Node 18+ and a local PostgreSQL server. Docker is not required.

**1. Database**

Create a PostgreSQL database and a dedicated application user. Run these commands in `psql` as a PostgreSQL administrator, replacing the password before use:

```sql
CREATE ROLE expense_tracker_app WITH LOGIN PASSWORD 'replace-with-a-strong-password';
CREATE DATABASE expense_tracker OWNER expense_tracker_app;
```

The backend creates its tables automatically on first start. Alternatively, use `database/schema.sql` as a reference or run it manually after creating the database.

Set the database connection values for your terminal session. In PowerShell:

```powershell
$env:DB_URL='jdbc:postgresql://localhost:5432/expense_tracker'
$env:DB_USERNAME='expense_tracker_app'
$env:DB_PASSWORD='replace-with-a-strong-password'
```

**2. Backend** (http://localhost:8080)

```bash
cd backend
mvn spring-boot:run
```

Set a real `JWT_SECRET` (32+ characters) for anything beyond local use.

**3. Frontend** (http://localhost:5173)

```bash
cd frontend
npm install
npm run dev
```

The dev server proxies `/api` to the backend, so no extra config is needed. Open http://localhost:5173, create an account and the default categories are added for you.

**Tests**

```bash
cd backend
mvn test
```

## Environment variables (backend)

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/expense_tracker` | JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / `postgres` | DB credentials |
| `JWT_SECRET` | dev placeholder | HMAC signing key, 32+ chars |
| `CORS_ORIGINS` | `http://localhost:5173` | Comma-separated allowed origins |

For a separately hosted frontend, set `VITE_API_URL` (for example `https://api.example.com/api`) when building it.

## API overview

All endpoints except `/api/auth/**` need the header `Authorization: Bearer <token>`.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Create account, returns token |
| POST | `/api/auth/login` | Log in, returns token |
| GET | `/api/users/me` | Current user |
| PUT | `/api/users/me/savings-goal` | Set monthly savings goal |
| GET / POST | `/api/categories` | List (`?type=`) / create |
| PUT / DELETE | `/api/categories/{id}` | Update / delete (blocked if it has transactions) |
| GET | `/api/transactions` | List with `type, categoryId, from, to, search, page, size` |
| POST | `/api/transactions` | Create |
| GET / PUT / DELETE | `/api/transactions/{id}` | Read / update / delete |
| GET | `/api/reports/summary?month=2026-11` | Monthly income, expense, savings |
| GET | `/api/reports/trend?year=2026` | Month-by-month income vs expense |
| GET | `/api/reports/categories?month=2026-11&type=EXPENSE` | Category-wise totals |
| GET | `/api/reports/insights?month=2026-11` | Stress score, profile, savings suggestions |

Example:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Jegan","email":"jegan@example.com","password":"password123"}'

curl -X POST http://localhost:8080/api/transactions \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{"amount":450.50,"type":"EXPENSE","description":"Lunch","date":"2026-11-27","categoryId":9}'
```

Errors look like:

```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "fieldErrors": { "amount": "must be at least 0.01" } }
```

## Data model

`users` 1—N `categories` 1—N `transactions` (and `users` 1—N `transactions`). Amounts are `NUMERIC(14,2)`; transactions are indexed on `(user_id, txn_date)` for fast filtering and monthly reports. See `database/schema.sql`.
