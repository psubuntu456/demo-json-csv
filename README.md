# Demo Spring Boot JSON→CSV

This small project accepts arbitrary JSON payloads from a frontend, saves them into a CSV file (dynamically updating headers when new keys appear), and generates a Java class source representing the payload fields. It also attempts to compile and load the generated class at runtime (if a JDK is available).

Quick start

1. Build and run with Maven (JDK 17+ required to compile generated classes at runtime).

If you don't have `mvn` installed you can use the included lightweight wrapper script:

```bash
chmod +x ./mvnw
./mvnw -DskipTests package
./mvnw spring-boot:run
```

Or, if you have Maven installed:

```bash
mvn -DskipTests package
mvn spring-boot:run
```

2. Open http://localhost:8080/ and paste JSON into the textarea, then Submit.

Files created at runtime

- `data/database.csv` — the CSV "database" (created/updated when payloads are received)
- `generated-src/...` — generated Java sources
- `target/generated-classes` — compiled generated classes (if JDK available)

Notes

- The CSV writer stores complex nested structures as JSON strings in the cell.
- The runtime compilation step requires the application to run on a JDK (not just a JRE).
