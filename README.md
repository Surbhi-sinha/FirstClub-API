# FirstClub API — Developer Testing Guide

## Overview

Base URL: `http://localhost:8080`  
Auth: Bearer JWT in `Authorization` header  
Content-Type: `application/json`

All `/auth/**` and `/plans/**` endpoints are public. Every other endpoint requires a valid JWT.

---

## 1. Setup

### Start the backend

```bash
cd FirstClub-api
./mvnw spring-boot:run
```

Requires MongoDB running and `MONGODB_URI` set in your environment:

```bash
export MONGODB_URI="mongodb://localhost:27017/firstclub"
```

### Tools

Pick any one:

| Tool    | Installation             |
|---------|--------------------------|
| curl    | Pre-installed on macOS   |
| Postman | https://www.postman.com  |
| HTTPie  | `brew install httpie`    |

---

## 2. Authentication

### Register a new user

**POST** `/auth/register`

```bash
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Test User",
    "email": "test@example.com",
    "password": "password123"
  }'
```

**Expected response — 200 OK**

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "userId": "6847a1c2f3e4b5d6e7f8a9b0",
  "email": "test@example.com",
  "name": "Test User",
  "message": "Registration successful"
}
```

**Error cases**

| Scenario              | Status | Error message                       |
|-----------------------|--------|-------------------------------------|
| Email already in use  | 409    | `"Email already registered"`        |
| Missing fields        | 400    | Validation error per field          |

---

### Login

**POST** `/auth/login`

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "password123"
  }'
```

**Expected response — 200 OK**

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "userId": "6847a1c2f3e4b5d6e7f8a9b0",
  "email": "test@example.com",
  "name": "Test User",
  "message": "Login successful"
}
```

**Error cases**

| Scenario           | Status | Error message               |
|--------------------|--------|-----------------------------|
| Wrong password     | 401    | `"Invalid credentials"`     |
| User not found     | 401    | `"Invalid credentials"`     |

> **Save the token** — every protected endpoint needs it:
> ```bash
> TOKEN="eyJhbGciOiJIUzI1NiJ9..."
> ```

---

## 3. Membership Plans

### List all plans

**GET** `/plans`  
Public — no token required.

```bash
curl http://localhost:8080/plans
```

**Expected response — 200 OK**

```json
[
  {
    "id": "...",
    "planType": "MONTHLY",
    "name": "Monthly Plan",
    "price": 499.0,
    "durationDays": 30,
    "supportedTiers": [...]
  },
  {
    "id": "...",
    "planType": "QUARTERLY",
    "name": "Quarterly Plan",
    "price": 1299.0,
    "durationDays": 90,
    "supportedTiers": [...]
  },
  {
    "id": "...",
    "planType": "YEARLY",
    "name": "Yearly Plan",
    "price": 4499.0,
    "durationDays": 365,
    "supportedTiers": [...]
  }
]
```

---

### Get a single plan

**GET** `/plans/{id}`

```bash
curl http://localhost:8080/plans/6847a1c2f3e4b5d6e7f8a9b0
```

**Error cases**

| Scenario      | Status | Error message           |
|---------------|--------|-------------------------|
| ID not found  | 404    | `"Plan not found: ..."`  |

---

## 4. Subscriptions

All subscription endpoints require `Authorization: Bearer <token>`.

### Subscribe to a plan

**POST** `/subscriptions`

Valid `planType` values: `MONTHLY`, `QUARTERLY`, `YEARLY`  
Valid `tierName` values: `SILVER`, `GOLD`, `PLATINUM`

```bash
curl -X POST http://localhost:8080/subscriptions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "planType": "MONTHLY",
    "tierName": "SILVER"
  }'
```

**Expected response — 200 OK**

```json
{
  "id": "...",
  "userId": "...",
  "planName": "Monthly Plan",
  "tierName": "SILVER",
  "status": "ACTIVE",
  "startDate": "2026-06-12T10:30:00",
  "endDate": "2026-07-12T10:30:00",
  "daysRemaining": 30,
  "plan": { ... },
  "tier": { ... }
}
```

**Error cases**

| Scenario                       | Status | Error message                                    |
|--------------------------------|--------|--------------------------------------------------|
| Already has active subscription| 409    | `"User already has an active subscription"`      |
| Invalid tier/plan              | 400    | `"Plan type X is not supported"`                 |
| No token                       | 403    | —                                                |

---

### Get my subscription

**GET** `/subscriptions/me`

```bash
curl http://localhost:8080/subscriptions/me \
  -H "Authorization: Bearer $TOKEN"
```

**Error cases**

| Scenario              | Status | Error message                              |
|-----------------------|--------|--------------------------------------------|
| No active subscription| 404    | `"No active subscription found for user"`  |

---

### Change tier

**PATCH** `/subscriptions/tier`

Upgrades or downgrades the tier on an existing active subscription.

```bash
curl -X PATCH http://localhost:8080/subscriptions/tier \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{ "newTierName": "GOLD" }'
```

**Expected response — 200 OK**  
Returns the updated subscription object (same shape as subscribe response).

**Error cases**

| Scenario                       | Status | Error message                                     |
|--------------------------------|--------|---------------------------------------------------|
| No active subscription         | 404    | `"No active subscription found for user"`         |
| Same tier as current           | 400    | `"Subscription is already on tier GOLD"`          |
| Concurrent modification        | 409    | `"Subscription was modified concurrently — please retry"` |

---

### Cancel subscription

**DELETE** `/subscriptions/me`

```bash
curl -X DELETE http://localhost:8080/subscriptions/me \
  -H "Authorization: Bearer $TOKEN"
```

**Expected response — 200 OK**

```json
{ "message": "Subscription cancelled successfully" }
```

---

## 5. Orders & Tier Progress

### Place an order

**POST** `/orders`

Simulates a completed purchase. Increments the user's order count and monthly spend, then re-evaluates their tier.  
`userId` must be sent explicitly in the request body — it is not extracted from the JWT here.

```bash
curl -X POST http://localhost:8080/orders \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "orderAmount": 2500.00,
    "userId": "6847a1c2f3e4b5d6e7f8a9b0"
  }'
```

**Expected response — 200 OK**

```json
{
  "userId": "...",
  "orderCount": 3,
  "totalMonthlySpend": 7500.0,
  "currentTierName": "SILVER",
  "message": "2 more orders or ₹0 more spend this month to reach GOLD"
}
```

**Tier upgrade thresholds**

| Tier     | Min orders (this month) | Min spend (this month) |
|----------|-------------------------|------------------------|
| SILVER   | 0                       | ₹0                     |
| GOLD     | 5                       | ₹5,000                 |
| PLATINUM | 15                      | ₹20,000                |

Either condition (orders OR spend) triggers an upgrade.

---

### Get tier progress

**GET** `/orders/progress/{userId}`

```bash
curl http://localhost:8080/orders/progress/6847a1c2f3e4b5d6e7f8a9b0 \
  -H "Authorization: Bearer $TOKEN"
```

**Expected response — 200 OK**

```json
{
  "userId": "6847a1c2f3e4b5d6e7f8a9b0",
  "orderCount": 3,
  "totalMonthlySpend": 7500.0,
  "currentTierName": "SILVER",
  "message": "2 more orders or ₹0 more spend this month to reach GOLD"
}
```

Returns a zero-progress Silver baseline if the user has no orders yet (never 404s).

---

### Get recent orders

**GET** `/orders/recent/{userId}`

Returns the last 5 orders placed by the user, newest first.

```bash
curl http://localhost:8080/orders/recent/6847a1c2f3e4b5d6e7f8a9b0 \
  -H "Authorization: Bearer $TOKEN"
```

**Expected response — 200 OK**

```json
[
  {
    "id": "...",
    "amount": 2500.0,
    "placedAt": "2026-06-12T10:45:00"
  },
  {
    "id": "...",
    "amount": 1800.0,
    "placedAt": "2026-06-12T09:20:00"
  }
]
```

Returns `[]` if the user has placed no orders.

---

## 6. End-to-End Test Flow

Run these in order to exercise the full happy path:

```bash
# Step 1 — Register
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Dev Tester","email":"dev@test.com","password":"test1234"}'

# Step 2 — Login and capture token + userId
RESPONSE=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"dev@test.com","password":"test1234"}')

TOKEN=$(echo $RESPONSE | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")
USER_ID=$(echo $RESPONSE | python3 -c "import sys,json; print(json.load(sys.stdin)['userId'])")

# Step 3 — Browse plans
curl http://localhost:8080/plans

# Step 4 — Subscribe (MONTHLY, SILVER)
curl -X POST http://localhost:8080/subscriptions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"planType":"MONTHLY","tierName":"SILVER"}'

# Step 5 — Place 5 orders to trigger GOLD upgrade
for i in 1 2 3 4 5; do
  curl -X POST http://localhost:8080/orders \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d "{\"orderAmount\":1100,\"userId\":\"$USER_ID\"}"
done

# Step 6 — Verify tier upgraded to GOLD
curl http://localhost:8080/orders/progress/$USER_ID \
  -H "Authorization: Bearer $TOKEN"

# Step 7 — Check recent orders list
curl http://localhost:8080/orders/recent/$USER_ID \
  -H "Authorization: Bearer $TOKEN"

# Step 8 — Manually upgrade to PLATINUM
curl -X PATCH http://localhost:8080/subscriptions/tier \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"newTierName":"PLATINUM"}'

# Step 9 — Verify subscription
curl http://localhost:8080/subscriptions/me \
  -H "Authorization: Bearer $TOKEN"

# Step 10 — Cancel
curl -X DELETE http://localhost:8080/subscriptions/me \
  -H "Authorization: Bearer $TOKEN"
```

---

## 7. Error Response Shape

All error responses follow this structure:

```json
{
  "error": "Human-readable message",
  "status": 404,
  "timestamp": "2026-06-12T10:30:00"
}
```

---

## 8. Common Failure Modes

| Symptom                                          | Likely cause                                                 | Fix                                                      |
|--------------------------------------------------|--------------------------------------------------------------|----------------------------------------------------------|
| `403 Forbidden` on protected endpoints           | Missing or expired JWT                                       | Re-login and use the new token                           |
| `"No active subscription found for user: null"` | JWT has null subject — user record had null `id` at login    | Log out, re-register or re-login after backend rebuild   |
| Tier progress not updating                       | Order not sent with correct `userId` in body                 | Confirm `userId` field is in the POST `/orders` body     |
| Recent orders always empty                       | Backend not rebuilt — `Order` documents not being saved yet  | Rebuild backend, then place new orders                   |
| Subscription expired immediately after creation | `startDate`/`endDate` were swapped (old bug, now fixed)      | Rebuild backend, cancel old sub, re-subscribe            |
| `409 Conflict` on tier change                   | Optimistic lock — concurrent modification                    | Retry the request                                        |

---

## 9. Postman Quick Setup

1. Create a new collection **FirstClub API**
2. Add a collection variable `baseUrl = http://localhost:8080`
3. Add a collection variable `token` (empty initially)
4. In the **Login** request → Tests tab, add:
   ```javascript
   const res = pm.response.json();
   pm.collectionVariables.set("token", res.token);
   pm.collectionVariables.set("userId", res.userId);
   ```
5. On all protected requests, set Authorization → Bearer Token → `{{token}}`
6. For POST `/orders`, set body to include `"userId": "{{userId}}"`
