# Campus Equipment Lending

Spring Boot Lab 02

This application maintains lending desk profiles and individual items of equipment. Each listing belongs to an existing lending desk. Loan requests, staff decisions, returns, authentication and pagination are not part of this lab.

## Setup

Requirements:

- Java 17 or later
- Apache Maven 3.9 or later
- Python 3 (only needed for the automated API checklist)

Open a terminal in the project directory and run:

```bash
mvn clean package
mvn spring-boot:run
```

The application runs at `http://localhost:8080`. To run the packaged application instead:

```bash
java -jar target/campus-equipment-lending-0.0.1-SNAPSHOT.jar
```

If port 8080 is already in use, stop the other process or run:

```bash
java -jar target/campus-equipment-lending-0.0.1-SNAPSHOT.jar --server.port=8081
```

## Database

The project uses H2, an embedded relational database. No separate database server or credentials need to be installed.

The default JDBC URL is `jdbc:h2:file:./data/campus-equipment-lending`, the username is `sa`, and the password is empty. Hibernate creates or updates the schema at startup. The database file is saved in the local `data/` directory, so data survives an application restart. Start the application from the same project directory each time.

The database contains profile and item tables, a foreign key from equipment items to profiles, and two tag collection tables. The profile email column has a unique constraint. Do not commit the generated database files.

## API endpoints

All requests with a body use `Content-Type: application/json`.

| Method | Endpoint | Controller method | Success |
|---|---|---|---|
| POST | /api/profiles | create | 201 |
| GET | /api/profiles | findAll | 200 |
| GET | /api/profiles/{id} | findById | 200 |
| PUT | /api/profiles/{id} | replace | 200 |
| PATCH | /api/profiles/{id} | patch | 200 |
| GET | /api/profiles/search?tag=media | searchByTag | 200 |
| POST | /api/listings | create | 201 |
| GET | /api/listings | findAll | 200 |
| GET | /api/listings/{id} | findById | 200 |
| PUT | /api/listings/{id} | replace | 200 |
| PATCH | /api/listings/{id} | patch | 200 |
| GET | /api/listings/search?tag=camera | searchByTag | 200 |
| GET | /api/listings/by-owner/{ownerId} | findByOwnerId | 200 |

Errors: 400 for invalid input, 404 for an unknown record or owner, and 409 for an existing contact email. Lists and searches with no matches return `[]`.

## Example requests

Create the sample lending desk:

```bash
curl -i -X POST http://localhost:8080/api/profiles \
  -H 'Content-Type: application/json' \
  -d '{"name":"Media Lab Lending Desk","email":"media-desk@example.test","description":"Camera and audio equipment","tags":["media"]}'
```

Example response on a fresh database:

```json
{
  "id": 1,
  "name": "Media Lab Lending Desk",
  "description": "Camera and audio equipment",
  "email": "media-desk@example.test",
  "tags": ["media"]
}
```

Create its equipment listing. Replace `ownerId` with the ID returned by the first request.

```bash
curl -i -X POST http://localhost:8080/api/listings \
  -H 'Content-Type: application/json' \
  -d '{"name":"Camera CAM-014","description":"Mirrorless camera kit with battery and bag","tags":["camera"],"ownerId":1}'
```

Example response:

```json
{
  "id": 1,
  "name": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery and bag",
  "ownerId": 1,
  "tags": ["camera"]
}
```

Search mixed-case tags and find listings for a desk:

```bash
curl 'http://localhost:8080/api/profiles/search?tag=MeDiA'
curl 'http://localhost:8080/api/listings/search?tag=CaMeRa'
curl http://localhost:8080/api/listings/by-owner/1
```

Replace an entire profile (all editable fields are required):

```bash
curl -i -X PUT http://localhost:8080/api/profiles/1 \
  -H 'Content-Type: application/json' \
  -d '{"name":"Media Production Desk","email":"media-desk@example.test","description":"AV equipment","tags":["media","audio"]}'
```

Replace an entire listing:

```bash
curl -i -X PUT http://localhost:8080/api/listings/1 \
  -H 'Content-Type: application/json' \
  -d '{"name":"Camera CAM-014","description":"Camera with spare battery","ownerId":1,"tags":["camera","video"]}'
```

Patch one field while preserving the other fields:

```bash
curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H 'Content-Type: application/json' \
  -d '{"description":"AV equipment and accessories"}'

curl -i -X PATCH http://localhost:8080/api/listings/1 \
  -H 'Content-Type: application/json' \
  -d '{"name":"Camera CAM-014 (Kit)"}'
```

## DTO and persistence decisions

- Each resource has its own CreateRequest, ReplaceRequest, PatchRequest and Response records under the `dto` package.
- Create and replace require non-blank names and descriptions, a non-null tag set, a valid contact email for profiles and a positive existing owner ID for items.
- PATCH is a partial update. Omitted fields and explicit JSON null are both treated as unchanged. An empty tags array clears the tags. Invalid non-null values still return 400.
- IDs are generated by JPA and are never writable through DTOs. A replacement preserves the record's ID.
- Tags are trimmed, normalized to lowercase and deduplicated in a set; an empty set is permitted. The custom JPQL queries match a complete tag, ignoring case, and return distinct records.
- Emails are normalized to lowercase and checked for conflicts. The database also enforces uniqueness.
- The item-to-owner relationship is stored using a required JPA ManyToOne foreign key. A response exposes only the owner ID, not a nested entity or lazy persistence state.
- The services handle DTO mapping, existence checks, uniqueness and update rules. Controllers delegate to services. The repositories extend JpaRepository.

## Verification

```bash
mvn clean package
python3 scripts/verify_api.py
```

The automated request checklist creates its own temporary file-backed database and chooses a free port, starts the packaged application, checks the sample flow, exercises both modules, and restarts the application against the same database. It does not modify the default database. It checks HTTP status codes, DTO fields, full PUT replacement, one-field PATCH preservation, explicit null handling, tags, owner transfer, duplicate email, validation, missing records and owners, and persisted data.

See [VERIFICATION.md](VERIFICATION.md) for the verification status and checklist.

### Postman

For manual testing, import `postman/Campus_Equipment_Lending.postman_collection.json` in Postman. Run the requests in order against a fresh database. The create requests set the profile and listing IDs automatically. Change the collection's baseUrl variable if the server uses a different port. Running the collection a second time against the same database will produce a duplicate-email response on the first create request; use a fresh database or a new email for repeat runs.
