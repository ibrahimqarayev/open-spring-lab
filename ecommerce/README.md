# 🛒 E-commerce Backend API

This project is part of **OpenSpringLab**.

The goal of this project is to **learn Spring Boot by building a simple e-commerce backend together**,
step by step, from beginner to more advanced concepts.

This is a **learning-focused project**, not a production system.

---

## 🎯 Project Goals

- Build a simple and clean backend API
- Practice Spring Boot fundamentals
- Learn how to work with GitHub (issues, branches, PRs)
- Collaborate with developers of different experience levels

---

## 🧑‍💻 Who Is This For?

- Beginners learning Spring Boot
- Developers who want hands-on backend experience
- Anyone who wants to practice teamwork using GitHub

No pressure.  
No deadlines.  
Learning by doing.

---

## 🛠️ Tech Stack (Current)

- Java 17
- Spring Boot
- Spring Web
- Spring Data JPA
- H2 Database
- Maven

More tools (Security, Docker, etc.) will be added in later stages.

---

## ▶️ How to Run the Project

### Prerequisites
- Java 17+
- Maven

### Run locally

```bash
cd ecommerce
mvn spring-boot:run
```
---
## 📍 API Endpoints

| Endpoint | Method | Description |
|---------|--------|-------------|
| `/categories` | GET | Retrieve a list of all categories. |
| `/categories/{id}` | GET | Retrieve a specific category by its ID. |
| `/categories` | POST | Create a new category. |
| `/categories/{id}` | PUT | Update an existing category by its ID. |
| `/categories/{id}` | DELETE | Delete a category by its ID. |
| `/orders` | GET | Retrieve a list of all orders. |
| `/orders/{id}` | GET | Retrieve a specific order by its ID. |
| `/orders` | POST | Create a new order. |
| `/orders/{id}` | PUT | Update an existing order (order items) by its ID. |
| `/orders/{id}` | DELETE | Delete an order by its ID. |
| `/products` | GET | Retrieve a list of all products. |
| `/products/{id}` | GET | Retrieve a specific product by its ID. |
| `/products?categoryId={categoryId}`| GET | Retrieve a list of products filtered by a specific category ID. |
| `/products` | POST | Create a new product. |
| `/products/{id}` | PUT | Update an existing product by its ID. |
| `/products/{id}` | DELETE | Delete a product by its ID. |

---

---

## 📚 Product API Endpoints

Base URL: `http://localhost:8080`

### 1. List / Search Products (Paginated)

`GET /products`

Supports optional keyword search, category filtering, price range filtering, pagination, and sorting.

#### Query Parameters

| Parameter | Type | Required | Default | Description |
|---|---|---|---|---|
| `keyword` | `string` | No | — | Case-insensitive partial match against product name |
| `category` | `string` | No | — | Case-insensitive match against category name |
| `minPrice` | `decimal` | No | — | Minimum product price (inclusive, `>= 0`) |
| `maxPrice` | `decimal` | No | — | Maximum product price (inclusive, `>= 0`, `>= minPrice`) |
| `page` | `integer` | No | `0` | Zero-based page index (`>= 0`) |
| `size` | `integer` | No | `10` | Page size (`1` to `100`) |
| `sortBy` | `string` | No | `name` | Sort field: `name` or `price` |
| `direction` | `string` | No | `asc` | Sort direction: `asc` or `desc` |

#### Example Request

```http
GET /products?keyword=phone&category=electronics&minPrice=500&maxPrice=50000&page=0&size=10&sortBy=price&direction=asc
```

#### Example Success Response (`200 OK`)

```json
{
  "content": [
    {
      "id": 1,
      "name": "Alpha Phone",
      "description": "Entry smartphone",
      "price": 600.00,
      "sku": "SKU-1",
      "stockQuantity": 20,
      "categoryId": 1
    },
    {
      "id": 2,
      "name": "Pro Phone Max",
      "description": "Flagship smartphone",
      "price": 1500.00,
      "sku": "SKU-2",
      "stockQuantity": 15,
      "categoryId": 1
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 2,
  "totalPages": 1,
  "first": true,
  "last": true,
  "empty": false,
  "sortBy": "price",
  "direction": "asc"
}
```

#### Example Validation Error Response (`400 Bad Request`)

```json
{
  "timestamp": "2026-12-29T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Minimum price must not be greater than maximum price",
  "path": "/products",
  "details": []
}
```

Validation errors include field-level details:

```json
{
  "timestamp": "2026-12-29T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "name: must not be blank",
  "path": "/categories",
  "details": [
    {
      "field": "name",
      "message": "must not be blank"
    }
  ]
}
```

### 2. Other Product Endpoints

- `GET /products/{id}` — Get a product by ID
- `GET /products?categoryId={categoryId}` — Get products by category ID
- `POST /products` — Create a new product
- `PUT /products/{id}` — Update an existing product
- `DELETE /products/{id}` — Delete a product

---

## 🗺️ Next Steps

- Check GitHub Issues
- Pick one beginner-friendly task
- Create a branch and open a Pull Request

Small contributions are welcome 🙂
