# Document Management Service

Spring Boot service for uploading, searching, and downloading PDF documents using MinIO as object storage and PostgreSQL as metadata database.

## Tech Stack

- Java 17
- Spring Boot 3.4.3
- PostgreSQL 15
- MinIO (object storage)
- Docker & Docker Compose
- JUnit 5 + Mockito + Testcontainers

## Prerequisites

- Docker Desktop running
- Java 17+
- Maven 3.9+

## Setup & Run

### Option 1 — Full Docker (recommended)

```bash
# Clone the repository
git clone <repo-url>
cd document-management-service-challenge

# Start all services (app + postgres + minio)
docker compose -f docker/docker-compose.yml up --build
```

The app will be available at `http://localhost:8080`.
MinIO console at `http://localhost:9001` (user: `minioUser`, pass: `minioPassword`).

### Option 2 — Local (app only, infra via Docker)

```bash
# Start only postgres and minio
docker compose -f docker/docker-compose.yml up postgres minio

# Run the app
./mvnw spring-boot:run
```

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `challenge` | Database name |
| `DB_USERNAME` | `postgresUser` | DB user |
| `DB_PASSWORD` | `postgresPassword` | DB password |
| `MINIO_URL` | `http://localhost:9000` | MinIO endpoint |
| `MINIO_ACCESS_KEY` | `minioUser` | MinIO access key |
| `MINIO_SECRET_KEY` | `minioPassword` | MinIO secret key |
| `MINIO_BUCKET` | `document-bucket` | Bucket name |

## Database Setup

The schema is initialized automatically via `docker/init-scripts/schema-init.sql` when using Docker Compose.

If running manually, execute the SQL script against your PostgreSQL instance:

```bash
psql -U postgresUser -d challenge -f docker/init-scripts/schema-init.sql
```

## API Endpoints

### Upload a document
```
POST /documents
Content-Type: multipart/form-data

Parameters:
  file          (required) PDF file
  user          (required) Owner username
  documentName  (required) Document name
  tags          (optional) One or more tags
```

Example:
```bash
curl -X POST http://localhost:8080/documents \
  -F "file=@/path/to/document.pdf" \
  -F "user=john" \
  -F "documentName=invoice-2024" \
  -F "tags=finance" \
  -F "tags=2024"
```

### Search documents
```
GET /documents

Parameters (all optional):
  userName      Filter by owner
  documentName  Filter by name (partial match)
  tags          Filter by one or more tags
  page          Page number (default: 0)
  size          Page size (default: 10)
```

Example:
```bash
curl "http://localhost:8080/documents?userName=john&tags=finance&page=0&size=10"
```

### Download a document
```
GET /documents/{id}/download
```

Returns a pre-signed MinIO URL valid for 60 minutes.

```bash
curl http://localhost:8080/documents/{id}/download
```

## Running Tests

### Unit tests (no Docker required)
```bash
./mvnw clean test
```

### Integration tests (Docker required)
```bash
./mvnw test -Pintegration
```

### All tests + coverage report
```bash
./mvnw clean verify
# Report available at: target/site/jacoco/index.html
```

## Large File Handling

The service handles files up to 500MB while running with only 50MB heap (`-Xmx40m`). This is achieved by:

1. Tomcat writes files > 2MB to disk instead of memory (`file-size-threshold: 2MB`)
2. MinIO uses multipart upload with 10MB chunks (`objectSize=-1, partSize=10MB`)
3. The JVM uses Serial GC which is more efficient at low heap sizes (`-XX:+UseSerialGC`)

## Project Structure

```
src/
├── main/java/.../
│   ├── config/         # MinIO client configuration
│   ├── controller/     # REST endpoints
│   ├── dto/            # Request and response DTOs
│   ├── entity/         # JPA entities (Document, Tag)
│   ├── exception/      # Custom exceptions + GlobalExceptionHandler
│   ├── mapper/         # Entity → DTO mapping
│   ├── repository/     # Spring Data JPA repositories
│   └── service/        # Business logic (DocumentService, MinioService)
└── test/java/.../
    ├── service/        # Unit tests (Mockito)
    ├── controller/     # Controller tests (MockMvc)
    └── integration/    # End-to-end tests (Testcontainers)
```
