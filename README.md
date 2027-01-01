# Home Repair Service Hub

Spring Boot backend for managing customer profiles and home repair request listings (`edu.sst.homerepairservicehub`).

## Tech Stack
- Java 21, Spring Boot 3.4.5
- Spring Web, Spring Data JPA, Spring Validation
- PostgreSQL (runtime), H2 (tests)

## Setup & Run

### 1. Start PostgreSQL
You can start a local PostgreSQL instance with Docker:

```bash
docker compose up -d
```

Or point the app to an existing PostgreSQL database using environment variables:

```bash
DB_URL=jdbc:postgresql://localhost:5432/homerepairhub
DB_USERNAME=postgres
DB_PASSWORD=postgres
```

### 2. Run the Application
With PostgreSQL:
```bash
mvn spring-boot:run
```

Or run locally with an in-memory H2 database (no PostgreSQL setup needed):
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

The server starts on `http://localhost:8080` (override with `SERVER_PORT=8081` if `8080` is busy).

### 3. Run Tests
Tests use an in-memory H2 database configured in PostgreSQL mode, so no external database is required:

```bash
mvn test
```

## API Endpoints

### Customer Profiles (`/api/profiles`)
- `POST /api/profiles` - Create a customer profile
- `GET /api/profiles?page=0&size=10` - Paginated list of profiles
- `GET /api/profiles/{id}` - Get a profile by ID
- `PUT /api/profiles/{id}` - Replace all fields of a profile
- `PATCH /api/profiles/{id}` - Partially update a profile (empty `{}` is a no-op; `tags: []` clears tags; explicit `null` for required fields is rejected)
- `GET /api/profiles/search?tag=plumbing&page=0&size=10` - Paginated search by tag

### Repair Request Listings (`/api/listings`)
- `POST /api/listings` - Create a repair request listing
- `GET /api/listings?page=0&size=10` - Paginated list of listings
- `GET /api/listings/{id}` - Get a listing by ID
- `PUT /api/listings/{id}` - Replace all fields of a listing
- `PATCH /api/listings/{id}` - Partially update a listing
- `GET /api/listings/search?tag=plumbing&page=0&size=10` - Paginated search by tag
- `GET /api/listings/by-owner/{ownerId}?page=0&size=10` - Paginated listings for an owner (returns `404` if the owner does not exist)

## Postman Collection
Import `postman_collection.json` into Postman to test CRUD flows, pagination, tag search, validation errors, duplicate email conflicts, and HTTP error responses.
