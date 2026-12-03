# REST Assured API Automation Framework

Java 17+, Maven, TestNG, Cucumber and REST Assured examples for API automation. The project includes schema/body validation, Hamcrest assertions, JSON data providers, auth patterns, request/response logging, Allure and Extent reports, and Bruno collections.

## Live API examples

Most examples use [DummyJSON](https://dummyjson.com/docs): login and bearer-token profile retrieval, product search, and simulated post CRUD. The posts feature includes a Scenario Outline to update different fields and typed values from an Examples table. Authentication features cover invalid credentials and requests without a token.

DummyJSON simulates create, update and delete responses; it does not persist them. The 418-prone Restful Booker test remains outside the default suite. A real persistent flow should use an owned staging API.

## Run locally

Prerequisites: Java 17+ and Maven 3.8+.

```bash
mvn clean test
```

Run the short API smoke suite for quick feedback, or the full regression suite explicitly:

```bash
mvn clean test -Psmoke
mvn clean test -Pregression
```

The default `mvn clean test` runs regression. Smoke includes core login/profile, product search, post listing, and schema/body validation. Pull requests run smoke tests; pushes, schedules, and manual workflow runs execute regression plus Bruno.

The active TestNG suite is `testng.xml`. Run only tagged Cucumber scenarios with:

```bash
mvn test -Dcucumber.filter.tags="@auth"
```

Cucumber outputs are written to `target/cucumber-report.*`. Extent reports are generated with a dark dashboard theme at `target/extent-reports/testng.html` and `target/extent-reports/cucumber.html`; open either HTML file in a browser to view test totals, pass/fail/skip charts, timing, categories, and environment details. GitHub Actions uploads these under the `java-test-reports` artifact for each run. Allure results are under `target/allure-results` (`mvn allure:serve` opens the report).

Examples demonstrate JSON Schema and Hamcrest validation; Java `List`, `Set`, `Map`, `Deque`, streams and lambdas; POJO request serialization and response deserialization; JSON-driven TestNG `DataProvider`; Basic auth against httpbin; and bearer-token authentication through REST Assured's OAuth2 access-token support. DummyJSON does not expose a complete OAuth2 grant/token-issuance flow. `UserLifecycleChainingTest` demonstrates create → retrieve → update → retrieve against a stateful in-memory HTTP test server, avoiding the non-persistence limitation of the public sample API.

REST Assured logs request method/URI and HTTP error responses for diagnosis. Authorization credentials/headers and normal response bodies are not logged.

## How the framework supports efficient delivery

- **API testing efficiency and faster regression:** dedicated `smoke` and `regression` Maven profiles; pull requests run the fast smoke subset, while scheduled and push runs cover the full suite.
- **Coverage and reliability:** Cucumber feature scenarios, JSON Schema/Hamcrest response assertions, positive and negative authentication cases, JSON-driven data sets, and a stateful create/retrieve/update chain test.
- **Reusable automation:** shared REST client, request-spec/auth helpers, routes, request/response POJOs and reusable Cucumber steps.
- **Defect identification/reporting:** response status/body assertions, request URI and error-response logging, Surefire XML, Cucumber output, and Extent/Allure reports uploaded as CI artifacts.
- **CI/CD integration:** GitHub Actions executes on pull requests, pushes, hourly and daily schedules, with separate Java and Bruno jobs and daily email reporting.

The `emilys` credentials in `src/test/resources/config.properties` are DummyJSON's public demo account. For another target, set `-Dtarget.app.base.url=...`, `-Dtarget.app.username=...`, and `-Dtarget.app.password=...`. Do not commit private credentials.

## Bruno collections

Two equivalent collections are included: `bruno/dummyjson-poc` (OpenCollection YAML) and `bruno/dummyjson-poc-bru` (`.bru`). Open either folder in Bruno, select the `local` environment, and run requests in sequence. From Node.js 22+, run the Bruno CLI from each collection root:

```bash
npx --yes @usebruno/cli@4.4.0 run --env local
```

## GitHub Actions

`.github/workflows/api-tests.yml` runs Maven/TestNG/Cucumber and both Bruno collections for pushes, pull requests, manual dispatch, and hourly. The daily `30 4 * * *` schedule is 10:00 AM IST; it produces a case-by-case pass/fail/skip email report and attaches reports.

Email delivery requires the repository variable `REPORT_EMAIL_TO` and Actions secrets `REPORT_EMAIL_FROM`, `SMTP_SERVER`, `SMTP_USERNAME`, and `SMTP_PASSWORD`; optionally set `SMTP_PORT` (defaults to 587). For Gmail use an App Password, not your normal account password. Without SMTP settings, the report still uploads as a workflow artifact.

## Project layout

```text
src/main/java/com/poc/framework/       Reusable REST client, configuration, routes, models and specs
src/test/java/com/poc/tests/           TestNG tests, auth, data provider and lifecycle chain
src/test/java/com/poc/tests/steps/     Cucumber step definitions
src/test/java/com/poc/tests/reporting/ TestNG Extent listener
src/test/java/com/poc/tests/models/    Response POJOs
src/test/resources/features/           Authentication, product and posts scenarios
src/test/resources/data/               JSON-driven test data
src/test/resources/                    Schemas and Extent settings
bruno/                                 YAML and .bru collections
scripts/                               Daily test-result report generator
.github/workflows/api-tests.yml        CI, schedules, reports and email
```
