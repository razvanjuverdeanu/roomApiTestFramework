# Meeting Room REST API – Automated Tests

Automated black-box REST API tests for the supplied meeting-room application (AUT), using Java 17, Maven, Cucumber/Gherkin, REST Assured, Lombok DTOs, Spring dependency injection (`@Autowired`), Java Faker and JUnit 5.

## Prerequisites

- Java JDK 17 or newer (the project compiles with Java 17).
- Apache Maven 3.8+.
- A running AUT instance accessible over HTTP.
- The AUT's test reset endpoint enabled: `POST /api/test/reset`.

By default, the suite targets `http://localhost:8080`.

## Run the suite


```bash
mvn clean test
```

To target another AUT instance:

```bash
mvn clean test -Dbase.url=http://localhost:8080
```

The base URL can also be supplied through the `BASE_URL` environment variable. The precedence is Maven/JVM property `-Dbase.url`, then `BASE_URL`, then the default URL.

## Test execution modes

The test suite supports both parallel and sequential execution.

### 1. Parallel execution (default)

Run:

```bash
mvn clean test
```

The suite uses two ordered Surefire executions against the same AUT and database:

- Scenarios without `@serial` run first, concurrently with a fixed pool of 4 threads.
- Scenarios tagged `@serial` run afterward, sequentially.

The parallel execution uses the Maven property `cucumber.parallel.enabled`, which defaults to `true`.

To change the parallel thread count, update these properties in `pom.xml`:

```xml
<cucumber.execution.parallel.config.strategy>fixed</cucumber.execution.parallel.config.strategy>
<cucumber.execution.parallel.config.fixed.parallelism>4</cucumber.execution.parallel.config.fixed.parallelism>
<cucumber.execution.parallel.config.fixed.max-pool-size>4</cucumber.execution.parallel.config.fixed.max-pool-size>
```

### 2. Sequential execution

To run all scenarios sequentially, disable Cucumber parallel execution:

```bash
mvn clean test -Dcucumber.parallel.enabled=false
```

In this mode:

- Scenarios without `@serial` run sequentially.
- Scenarios tagged `@serial` also run sequentially.
- The two Surefire executions remain ordered: the parallel-group execution runs first (with parallelism disabled), followed by the serial execution.
- The `@Before("@serial")` hook continues to reset the application before each tagged scenario.

No source-code changes are required when switching between the two execution modes.

### 3. Choosing the execution mode

| Mode | Command | Execution |
|---|---|---|
| Parallel | `mvn clean test` | Non-serial scenarios run concurrently; serial scenarios run afterward |
| Sequential | `mvn clean test -Dcucumber.parallel.enabled=false` | All scenarios run sequentially |

### **TL;DR – Run all tests sequentially**

If you want to run all scenarios sequentially instead of in parallel, make these two changes:

In pom.xml, set parallel execution to false:

<cucumber.execution.parallel.enabled>false</cucumber.execution.parallel.enabled>

In Hooks.java, disable the tag-specific reset hook by commenting out @Before("@serial") and use a regular @Before hook instead:

@Before
public void resetApplicationState() {
// Reset application state
}

This makes the reset hook execute before every scenario, regardless of its tags.

## Test reports

After a test run, open:

- `target/cucumber-report.html` – human-readable Cucumber HTML report.
- `target/cucumber.json` – machine-readable Cucumber results.
- `target/surefire-reports/` – Maven Surefire test execution reports and logs.

## Test isolation and repeatability

The suite uses two ordered Surefire executions against the same AUT and database:

- Scenarios without `@serial` run first. They do not call the global reset endpoint and create/use their own reservation IDs and dynamically generated intervals.
- Scenarios tagged `@serial` run afterward, sequentially. A Cucumber `@Before("@serial")` hook calls `POST /api/test/reset` before each such scenario and verifies `{"status":"RESET_COMPLETED"}`.

The scenarios that inspect global reservation-list state (`List active and cancelled reservations in ascending ID order` and `Return an empty list when no reservations exist`) are tagged `@serial`, because their assertions depend on the complete shared database state.

The scenarios that assert reservation ID `999` is missing are also tagged `@serial` to ensure that the ID is guaranteed to be absent.

The serial phase runs after the parallel phase, so its reset cannot interfere with concurrent scenarios.

Parallel scenarios must not assume a globally empty reservation list or fixed next reservation ID. Their test data uses dynamic future intervals to reduce collisions.

## Project layout

```text
src/test/java/com/example/booking/
  client/       HTTP operations (REST Assured)
  model/        Lombok request and response DTOs
  config/       Base URL configuration
  context/      Per-scenario state
  steps/        Cucumber step definitions and reset hook
  runners/      JUnit Cucumber runner
  support/      Faker-backed test data factory
src/test/resources/features/
  reservations.feature
  rooms.feature
  availability.feature
```

## Request and response models (Lombok)

The project uses Spring's `@Autowired` for dependency injection of the API client, scenario context and test data factory into Cucumber glue. Cucumber's Spring integration (`cucumber-spring`) manages the Spring test context, and `ScenarioContext` is scenario-scoped. Java Faker (`com.github.javafaker:javafaker`) generates valid employee email addresses for scenarios that do not specify an email explicitly. Fixed timestamps remain in place for interval-boundary tests so those cases are repeatable.

The project uses JUnit 5 with the Cucumber JUnit Platform engine and Lombok (`@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`) for typed API models:

- `model/request/CreateReservationRequest` – JSON body for creating a reservation.
- `model/response/ReservationResponse` – create, retrieve, list and cancel reservation responses.
- `model/response/RoomResponse` – room list and room detail responses.
- `model/response/AvailabilityResponse` – room availability response.
- `model/response/ResetResponse` – reset endpoint response.

REST Assured serializes request DTOs to JSON and deserializes response bodies into the response DTOs used by the step definitions. Lombok annotation processing is configured in the Maven compiler plugin.

## Coverage overview

- Create reservations: required fields, email validation, offset timestamps, duration boundaries, ordering, overlap rules and adjacent intervals.
- List/retrieve reservations: ACTIVE and CANCELLED records, ascending IDs and retrieval of cancelled reservations.
- Cancel reservations: cancellation persistence, idempotent repeated cancellation, missing IDs and releasing the room's time slot.
- Rooms: predefined room data, ascending IDs, room lookup and missing room.
- Availability: active versus cancelled reservations, overlaps, adjacent intervals and the same interval validation rules as creation.
- Test reset: invoked and checked before each `@serial` scenario.

## Notes on API contract assumptions

The supplied specification explicitly states HTTP 404 for missing reservations (cancellation) and the project asserts that contract. For successful create/cancel operations, tests assert a 2xx status where the specification did not state the exact success code. For invalid input, tests assert a 4xx client-error response because the exact validation status (for example 400 versus 422) was not specified. The tests assert HTTP 200 for successful GET operations and the reset response's status payload.

The availability endpoint uses the required path parameter `id` and query parameters `startTime` and `endTime`. REST Assured performs query-parameter encoding; offset values containing `+` are sent URL-encoded rather than being interpreted as spaces.