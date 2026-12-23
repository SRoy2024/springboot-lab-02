# Verification checklist

Run `mvn clean package` and then `python3 scripts/verify_api.py`.

| Requirement | Expected result |
|---|---|
| Create profile and listing | 201, generated IDs |
| List and retrieve both modules | 200, DTO fields only |
| Replace both modules | 200, complete editable state, same ID |
| Patch one field | 200, other fields unchanged |
| Patch explicit null | 200, unchanged fields |
| Patch tags with empty array | 200, cleared tags |
| Search with mixed-case tag | 200, complete case-insensitive match |
| Search partial or missing tag | 200, empty array for no matching tag |
| Search with blank/missing parameter | 400 |
| Invalid input | 400 |
| Missing record/owner | 404 |
| Duplicate email on create/update | 409 |
| Existing owner with/without listings | 200, matching DTOs or empty array |
| Unknown owner lookup | 404 |
| Restart and retrieve | Saved profiles, items, tags and relationship retained |

## Executed verification (23 December 2026)

The main Java source files were compiled using the installed Java compiler module with source and target level 17. The application was launched with Spring Boot 3.5.8 and its runtime dependency classpath on Java 21. It was also repackaged as an executable Spring Boot JAR using Spring Boot loader tools, and the supplied scripts/verify_api.py was run independently against that JAR. Both runs used temporary file-backed H2 databases.

**Result: all 58 HTTP checks passed, including persistence after a full application restart.** The execution log is below.

Both runs passed all 58 checks. The log below is from the executable JAR run. The environment did not provide a full JDK release-symbol archive, so the usual Maven lifecycle with its Java 17 release flag was not fully verified here. Run the normal Maven package and JUnit smoke test on a full JDK 17+ installation using the README instructions.


```text
PASS GET   /api/profiles -> 200
PASS GET   /api/listings -> 200
PASS POST  /api/profiles -> 201
PASS POST  /api/profiles -> 201
PASS GET   /api/profiles/1 -> 200
PASS GET   /api/profiles -> 200
PASS GET   /api/profiles/search?tag=MeDiA -> 200
PASS GET   /api/profiles/search?tag=med -> 200
PASS GET   /api/profiles/search?tag=unmatched -> 200
PASS GET   /api/profiles/search?tag=%20 -> 400
PASS POST  /api/profiles -> 409
PASS POST  /api/profiles -> 400
PASS POST  /api/profiles -> 400
PASS POST  /api/profiles -> 400
PASS GET   /api/profiles/999999 -> 404
PASS PUT   /api/profiles/1 -> 400
PASS PUT   /api/profiles/1 -> 409
PASS PATCH /api/profiles/1 -> 409
PASS PATCH /api/profiles/1 -> 400
PASS GET   /api/profiles/1 -> 200
PASS POST  /api/listings -> 201
PASS GET   /api/listings -> 200
PASS GET   /api/listings/1 -> 200
PASS GET   /api/listings/search?tag=CaMeRa -> 200
PASS GET   /api/listings/search?tag=cam -> 200
PASS GET   /api/listings/search?tag=unmatched -> 200
PASS GET   /api/listings/search -> 400
PASS GET   /api/listings/by-owner/1 -> 200
PASS GET   /api/listings/by-owner/2 -> 200
PASS GET   /api/listings/by-owner/999999 -> 404
PASS GET   /api/listings/999999 -> 404
PASS POST  /api/listings -> 404
PASS POST  /api/listings -> 400
PASS POST  /api/listings -> 400
PASS PUT   /api/listings/1 -> 400
PASS PATCH /api/listings/1 -> 404
PASS PUT   /api/listings/1 -> 404
PASS PATCH /api/listings/1 -> 400
PASS GET   /api/listings/1 -> 200
PASS PUT   /api/profiles/1 -> 200
PASS PATCH /api/profiles/1 -> 200
PASS PATCH /api/profiles/1 -> 200
PASS GET   /api/profiles/search?tag=MEDIA -> 200
PASS GET   /api/profiles/search?tag=AuDiO -> 200
PASS PUT   /api/listings/1 -> 200
PASS GET   /api/listings/by-owner/1 -> 200
PASS GET   /api/listings/by-owner/2 -> 200
PASS PATCH /api/listings/1 -> 200
PASS PATCH /api/listings/1 -> 200
PASS PATCH /api/listings/1 -> 200
PASS PATCH /api/listings/1 -> 200
PASS PATCH /api/listings/1 -> 200
PASS GET   /api/listings/search?tag=ViDeO -> 200
PASS GET   /api/profiles/1 -> 200
PASS GET   /api/listings/1 -> 200
PASS GET   /api/listings/by-owner/1 -> 200
PASS GET   /api/profiles/search?tag=audio -> 200
PASS GET   /api/listings/search?tag=camera -> 200
All 58 HTTP checks passed, including persistence after restart.
```
