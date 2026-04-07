
# Expense Splitter & Debt Tracker

A REST API built with Java, Spring Boot, Hibernate, and MySQL. The idea is pretty simple — you have a group of people, someone pays for something, and the app figures out who owes what. The interesting part is the debt simplification: instead of tracking every individual transaction, it computes the minimum number of payments needed to settle the whole group.

## What it does

- Users can register, log in, and get a JWT token
- Create groups and invite other users by email
- Add expenses with three split modes:
  - **Equal** — everyone pays the same
  - **Percentage** — you define what % each person covers
  - **Exact** — manually enter each person's share
- View the raw debt ledger or the simplified version (fewer transactions, same result)
- Mark debts as settled and view history

## Tech stack

- Java 17
- Spring Boot 3.x
- Spring Security + JWT
- Spring Data JPA + Hibernate
- MySQL 8

## Getting started

**Prerequisites:** Java 17+, Maven, MySQL 8

1. Create the database:
```sql
CREATE DATABASE expense_splitter;
```

2. Update `src/main/resources/application.properties` with your MySQL credentials and a JWT secret.

3. Run the app:
```bash
mvn spring-boot:run
```

The server starts on `http://localhost:8080`. Hibernate will auto-create the tables on first run.

## API overview

### Auth
```
POST /api/auth/register   - create account
POST /api/auth/login      - returns JWT token
```

All other endpoints need `Authorization: Bearer <token>` in the header.

### Groups
```
POST   /api/groups                          - create a group
GET    /api/groups                          - list your groups
GET    /api/groups/{id}                     - group details
POST   /api/groups/{id}/members             - add member by email
DELETE /api/groups/{id}/members/{userId}    - remove member
```

### Expenses
```
POST   /api/groups/{groupId}/expenses              - add expense
GET    /api/groups/{groupId}/expenses              - list expenses
GET    /api/groups/{groupId}/expenses/{id}         - expense detail
PUT    /api/groups/{groupId}/expenses/{id}         - edit expense
DELETE /api/groups/{groupId}/expenses/{id}         - delete expense
```

### Debts
```
GET  /api/groups/{groupId}/debts              - raw debts
GET  /api/groups/{groupId}/debts/simplified   - simplified (minimum transactions)
GET  /api/groups/{groupId}/debts/my           - your balances
GET  /api/groups/{groupId}/debts/history      - settled debts
POST /api/groups/{groupId}/debts/settle/{id}  - mark as settled
```

## Example — adding an expense

```json
POST /api/groups/1/expenses
{
  "title": "Dinner",
  "amount": 1200.00,
  "splitType": "PERCENTAGE",
  "splits": [
    { "userId": 1, "share": 50 },
    { "userId": 2, "share": 30 },
    { "userId": 3, "share": 20 }
  ]
}
```

## How the debt simplification works

After each expense, the app recalculates debts for the whole group. Instead of storing A→B and B→C separately, it computes each person's net balance and uses a greedy algorithm to find the minimum number of payments that clears everyone. So if Alice owes Bob ₹300 and Bob owes Charlie ₹300, the simplifier collapses that into: Alice pays Charlie ₹300 directly.

## Running tests

```bash
mvn test
```

The `DebtSimplifierTest` covers the core algorithm — cycles, empty inputs, settled debts, direct payments.
