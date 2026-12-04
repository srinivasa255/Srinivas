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

The framework's API logger records the HTTP method, path, status, and elapsed time for diagnosis. It omits query strings, headers, and request/response bodies; avoid placing secrets or personal data in URL path segments.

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

`.github/workflows/api-tests.yml` runs Maven/TestNG/Cucumber and both Bruno collections for pushes, pull requests, manual dispatch, and hourly. The daily `30 4 * * *` schedule is 10:00 AM IST; that run also runs the local JMeter E2E plan and sends one consolidated email with case-by-case pass/fail/skip results and per-sampler performance timings. Failed Java, Bruno, and JMeter runs are retried once; the report is sent with the final result even if the retry fails. The email contains the full functional and performance summary; download detailed JMeter dashboard/JTL files from the linked Actions run artifacts.

Email delivery uses repository variables `REPORT_EMAIL_TO` and `REPORT_EMAIL_FROM`, plus Actions secrets `SMTP_SERVER`, `SMTP_USERNAME`, and `SMTP_PASSWORD`; optionally set `SMTP_PORT` (defaults to 587). For Gmail use an App Password, not your normal account password. Manually dispatching the API workflow sends a consolidated test email; manually dispatching the standalone JMeter workflow sends a JMeter-only test email. Without SMTP settings, reports still upload as workflow artifacts.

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

## End-to-end API lifecycle example

`UserLifecycleChainingTest` shows how an API test can carry data from one request into the next. It runs against a stateful in-memory API provided by MockWebServer, so the example demonstrates real persistence during the test without relying on a public demo API that may simulate writes.

The test starts with `POST /users`, sending this JSON:

```json
{
  "name": "Srinivas",
  "role": "qa"
}
```

The API responds with HTTP `201 Created` and a generated `id`:

```json
{
  "name": "Srinivas",
  "role": "qa",
  "id": 101
}
```

The test extracts `id` from that POST response and uses it in `GET /users/101`. It checks for HTTP `200 OK` and confirms the returned `name` is `Srinivas`. This is request chaining: the next endpoint is built with the ID returned by the previous endpoint, rather than a hard-coded ID.

Next, the test sends `PUT /users/101` with:

```json
{
  "role": "senior-qa"
}
```

The PUT response is checked for HTTP `200 OK` and the updated `role`. The test then makes another `GET /users/101` and verifies that the response still contains `"role": "senior-qa"`. This final GET proves the update was retained by the stateful test API, rather than only echoed in an update response.

In short, the full sequence is:

```text
POST /users
  -> response: 201, id=101, name="Srinivas", role="qa"
GET /users/101
  -> response: 200, name="Srinivas"
PUT /users/101 with {"role":"senior-qa"}
  -> response: 200, role="senior-qa"
GET /users/101
  -> response: 200, role="senior-qa" (confirms the update persisted)
```

Run this example with the regression suite (`mvn clean test -Pregression`); it is not part of the smoke profile. The API state exists only in memory for the test run and is cleared when the test server shuts down.

The separate `PostsApiTest` examples call DummyJSON: `POST /posts/add` sends `title`, `body`, and `userId`, then validates the returned `id` and `title`; `PUT /posts/1` sends a changed `title` and validates the returned post. DummyJSON simulates these writes and does not persist them, so a later GET is not evidence that the update was saved. The stateful POST → GET → PUT → GET persistence check is provided by `UserLifecycleChainingTest` instead.

## Client demo runbook

This is a working API-automation POC, not a claim that the framework has been production-certified. The existing choices are appropriate for demonstrating reusable automation: REST Assured performs HTTP calls, TestNG runs and groups tests, Cucumber expresses business-readable scenarios, Bruno offers a second client, MockWebServer provides a deterministic stateful lifecycle, and Extent/Allure plus GitHub Actions expose results. For a real client rollout, replace the public demo endpoints with an authorized client-owned test environment and add that API's contract, data, and security rules.

### Suggested 5-10 minute walkthrough

1. **Explain the test layers.** Show `RestClient`, `SpecFactory`, `Routes`, configuration, and the product response schema. Point out that test cases reuse common request setup rather than each building their own HTTP client.
2. **Run fast feedback.** Run `mvn clean test -Psmoke`. The suite covers login/profile, product search, post listing, and response-schema/body validation.
3. **Show one real chained lifecycle.** In `UserLifecycleChainingTest`, create a user with POST, take the generated `id` from the response, GET that resource, update its `role` with PUT, and GET again to prove the in-memory service retained the update. The generated ID is dynamic; `101` is only an illustrative value.
4. **Show a controlled negative case.** Run `mvn clean test -Pregression "-Dcucumber.filter.tags=@auth"` to execute the authentication-tagged Cucumber scenarios. The suite expects invalid credentials and a profile request without a token to be rejected. These are expected negative tests, so a correct rejection is reported as a pass.
5. **Show diagnosis and reports.** Open `target/extent-reports/testng.html` and, after regression, `target/extent-reports/cucumber.html`. The TestNG report includes test outcomes and safe API-call metadata (method, path, status, elapsed time); request/response bodies, headers, and query strings are not added by the framework's API logger.
6. **Show CI evidence.** Open the latest run in the repository's Actions tab. Its job summaries show JUnit test totals and link to that run's downloadable artifacts. Download and unzip `java-test-reports` to open the Extent HTML locally; `allure-report` and `bruno-junit-report` are separate artifacts.

The local API-call log intentionally omits query strings, headers, and bodies to avoid exposing tokens or personal data in a demo report. The API path is logged, so avoid putting secrets or personal data in URL path segments. For a client implementation, also configure application-level redaction and retention policies before storing reports.

### API contract and controlled failure examples

`src/test/resources/contracts/dummyjson-openapi.yaml` documents the product-list operation and references `src/test/resources/schemas/products-schema.json`. `ResponseBodyValidationTest` calls `GET /products`, checks status and content type, then validates the returned JSON against that referenced schema. This demonstrates response-shape contract checking; it is not a full OpenAPI request/response validator or a substitute for generating tests from the client's complete OpenAPI definition.

The authentication feature contains two intentional negative cases: bad login credentials and an unauthenticated profile request. For a demo, explain the expected 400/401 response, then show that an unexpected status or response shape fails the assertion and appears as a failure in the test report. Do not introduce a broken assertion or modify a shared endpoint during a client presentation just to manufacture a red test.

### Configure a client-owned environment

`ConfigManager` resolves values in this order: Java system property, environment variable, then `src/test/resources/config.properties`. Environment names are the property names uppercased with dots converted to underscores. For example, `target.app.base.url` maps to `TARGET_APP_BASE_URL`.

PowerShell local example:

```powershell
$env:TARGET_APP_BASE_URL = "https://api.qa.example.com"
$env:TARGET_APP_USERNAME = "demo-user"
$env:TARGET_APP_PASSWORD = "use-a-local-secret-value"
$env:TEST_ENVIRONMENT = "qa"
mvn clean test -Psmoke
```

Alternatively, pass system properties to Maven with `-Dtarget.app.base.url=...`, `-Dtarget.app.username=...`, and `-Dtarget.app.password=...`. Do not commit real credentials, production tokens, or customer data. The checked-in `emilys` account is a public DummyJSON demo account, not a client credential.

For GitHub Actions, configure repository variable `TARGET_APP_BASE_URL`, `TARGET_APP_USERNAME`, and `TEST_ENVIRONMENT`, plus repository secret `TARGET_APP_PASSWORD`. Defaults retain the public DummyJSON demo. The Bruno examples still target DummyJSON and are not switched by these Java environment variables. Before pointing this POC at a client system, obtain authorization, use a dedicated non-production test account, and ensure the test data is safe to create and modify.

### POC capability and production-readiness boundary

| Area | Demonstrated now | Needed for a client production rollout |
|---|---|---|
| API flows | Authentication, catalog reads, simulated DummyJSON post writes, and a stateful in-memory POST → GET → PUT → GET lifecycle | Execute lifecycle tests against an authorized client staging API and define cleanup/unique test-data strategy |
| Validation | Status/body assertions, Hamcrest checks, JSON Schema validation, and an OpenAPI-described product response | Validate the full OpenAPI contract, including request bodies, headers, error responses, and compatibility policy |
| Reuse and data | Shared REST client/specs, POJOs, Cucumber, JSON test data, Java collections and streams | Agree naming, ownership, fixtures, and business acceptance criteria with the client team |
| Diagnostics | Extent/Allure, Surefire/Cucumber/Bruno JUnit output, safe method/path/status/timing telemetry | Add client-approved trace/correlation IDs and redaction rules; establish report access and retention |
| CI/CD | GitHub Actions for PR smoke checks, scheduled/push regression, Bruno, artifacts, and optional daily email | Connect to the client's source-control organization, secrets policy, approvals, notifications, and deployment gates |
| Non-functional quality | Functional/API examples only | Add agreed performance, reliability, accessibility/security, and cross-environment checks where in scope |

This POC does not currently prove persistence against DummyJSON, run production traffic, perform load testing, fully validate the OpenAPI document, or provide a permanent public report URL. GitHub Actions artifacts are downloadable and retained for a limited period; they are not a hosted Extent dashboard. Schedule and recipient email delivery also depend on the repository's SMTP secrets being configured.

### Suggested client-facing explanation

> “This POC shows how we can turn API requirements into repeatable smoke and regression checks. Tests share a reusable REST Assured client, validate status and response data, and publish readable results through Extent and CI. The lifecycle example creates a resource, carries the returned ID into later requests, updates it, and reads it back to verify persistence against a stateful test service. The public DummyJSON CRUD examples are simulations, so we distinguish those from the persistent lifecycle test. To productionize the approach, we would connect the same patterns to your approved staging API, validate against your full API contract, and apply your data, secrets, reporting, and CI policies.”

## JMeter API performance demo

The repository includes `jmeter/api-e2e-performance.jmx`, a low-volume JMeter plan that exercises the POC endpoint patterns as one sequential journey:

```text
POST /auth/login -> extract access token
GET /auth/me -> send bearer token
GET /products/search?q=phone
GET /products?limit=10&select=id,title,price
GET /posts
POST /posts/add -> extract generated post ID
GET /posts/{generatedId}
PUT /posts/{generatedId}
GET /posts/{generatedId} -> assert updated title is returned
DELETE /posts/{generatedId} -> clean up created test data
```

By default this plan is deliberately small: 1 virtual user and 3 journeys. At most 5 users and 5 loops are available in the manual GitHub Actions workflow. This is a functional performance-baseline demonstration, not a capacity, stress, soak, or production performance test.

### Safe target and interpreting the numbers

The JMeter workflow starts `scripts/performance_demo_api.py` and runs the plan against that stateful API fixture on `127.0.0.1:8089`. The fixture models the endpoint behavior and lets the POST → GET → PUT → GET chain persist and be verified. **Its latency and throughput are measurements of the local Python fixture plus the GitHub runner, not DummyJSON, a customer API, or a production service.** DummyJSON's write operations are simulated and are intentionally not load-tested.

Use the results to verify the plan, assertions, data extraction, report generation, and CI artifact path. They do not establish client-facing SLOs. To measure a customer-owned test/staging system, get written authorization, agree on a safe request rate and test-data cleanup plan, update the plan/fixture for the real API's contract and authentication, and run from an approved load-generator environment. Do not point this plan at public/demo APIs or production systems without explicit authorization.

### Run locally on Windows

Install Apache JMeter 5.6.3 and Java 17+, then open two PowerShell terminals. Start the local stateful API in the first:

```powershell
py scripts\performance_demo_api.py
```

In the second terminal, set `$JMeterHome` to your JMeter installation directory, then run:

```powershell
$JMeterHome = "C:\tools\apache-jmeter-5.6.3"
New-Item -ItemType Directory -Force target\performance | Out-Null
& "$JMeterHome\bin\jmeter.bat" "-n" `
  "-t" "jmeter\api-e2e-performance.jmx" `
  "-Jhost=127.0.0.1" "-Jport=8089" "-Jusers=1" "-Jloops=3" `
  -l target\performance\results.jtl `
  -e -o target\performance\html-report
```

If `target\performance\html-report` already exists from a previous run, remove that specific generated report directory before using `-o` again. The raw JTL sample data is written to `target\performance\results.jtl`; the interactive HTML dashboard is at `target\performance\html-report\index.html`.

### GitHub Actions performance report

Open **Actions → JMeter API Performance Demo → Run workflow** and choose 1, 2, or 5 users and 1, 3, or 5 complete journeys per user. The daily API workflow calls this JMeter plan at 10:00 AM IST (`30 4 * * *` UTC), alongside the Java and Bruno suites, and includes its sampler metrics in the single consolidated daily email. The standalone JMeter workflow is available for manual runs. It downloads pinned Apache JMeter 5.6.3, starts only the local fixture, retries a failed plan once, adds sample count/error/average/p95/max timings to the Actions run summary, and uploads `jmeter-performance-report` with the HTML dashboard, raw JTL, and fixture log. Artifacts are retained for 14 days. The report shows a row for each endpoint sampler so the E2E flow's steps can be compared individually.

The JMeter email uses the same repository configuration as the daily API email: set `REPORT_EMAIL_TO` and `REPORT_EMAIL_FROM` as repository variables and `SMTP_SERVER`, `SMTP_USERNAME`, and `SMTP_PASSWORD` as Actions secrets; optionally set `SMTP_PORT` (defaults to 587). Daily emails include both functional and performance results; manual standalone JMeter runs send a JMeter-only report.
