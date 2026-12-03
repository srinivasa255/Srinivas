# REST Assured API Automation POC

A Java 17+, Maven, TestNG, Cucumber and REST Assured API automation framework. It includes response contract/body validation, Hamcrest matchers, Java collections/streams/lambdas, JSON-backed data providers, auth examples, two Bruno collection formats, GitHub Actions CI, and Allure/Extent reports.

## Live API examples

The default test suite uses [DummyJSON](https://dummyjson.com/docs), a public sample API:

- Login and fetch the authenticated user profile with a bearer token.
- Search the product catalog.
- List posts and exercise create, update and delete responses.
- Run the same auth, product and posts flows from Gherkin feature files with Cucumber and TestNG.
- Update selected post fields from a Cucumber Scenario Outline and Examples table.

**Important:** DummyJSON's create, update and delete endpoints simulate writes. They return example responses but do not persist changes. This makes them useful for a public POC, not a substitute for testing persisted CRUD against an owned staging API. The previous Restful Booker test is retained as `BookingE2ETest`, but is intentionally omitted from the default suite because that public host has returned `418 I'm a Teapot` in this environment.

## Run locally

Prerequisites: Java 17+ and Maven 3.8+.

```bash
mvn clean test
```

The active TestNG suite is `testng.xml`. To generate and open the Allure report:

```bash
mvn allure:serve
```

Run only selected Cucumber features with tags:

```bash
mvn test -Dcucumber.filter.tags="@auth"
```

Cucumber HTML, JSON and JUnit reports are written under `target/cucumber-report.*`. Extent reports are generated at `target/extent-reports/testng.html` and `target/extent-reports/cucumber.html`, including TestNG statuses and detailed Cucumber scenarios. REST Assured logs request method/URI and HTTP error responses for diagnosis without logging credentials or authorization headers.

Java examples include JSON Schema and Hamcrest assertions; `List`, `Set`, `Map`, `Deque`, streams and lambdas; POJO request serialization and profile deserialization; JSON-driven TestNG `DataProvider` cases; Basic authentication against httpbin; and bearer-token/OAuth2-style authentication with DummyJSON. The OAuth2 example demonstrates use of a supplied access token; the public sample API does not provide a complete OAuth2 authorization/token-issuance flow.

The posts Scenario Outline updates different fields and typed values from its Examples table. Authentication scenarios include invalid-login and unauthenticated responses. DummyJSON simulates writes and does not persist them, so a true persistent create/retrieve/update chain must target an owned staging API; these sample write responses do not represent database state.

The sample API base URL can be overridden without editing files:

```bash
mvn clean test -Dtarget.app.base.url=https://dummyjson.com
```

The sample `emilys` credentials in `src/test/resources/config.properties` are DummyJSON's public demo account. For another API, supply its test credentials through JVM system properties (`-Dtarget.app.username=... -Dtarget.app.password=...`) or update the local configuration. Do not put private credentials in source control.

## Run with Bruno

Two equivalent Bruno collections are included: `bruno/dummyjson-poc` uses OpenCollection YAML, and `bruno/dummyjson-poc-bru` uses Bruno's `.bru` format.

1. Install [Bruno](https://www.usebruno.com/downloads) and open either collection folder in the app.
2. Select the `local` environment.
3. Run requests in sequence. The login request saves the access token for the authenticated-profile request.

To run either collection from a terminal (Node.js 22+), use its collection directory:

```bash
cd bruno/dummyjson-poc
npx --yes @usebruno/cli@4.4.0 run --env local

cd ../dummyjson-poc-bru
npx --yes @usebruno/cli@4.4.0 run --env local
```

In Windows PowerShell, use `npx.cmd` in place of `npx` if script execution is restricted.

Both collections include login, authenticated profile, product search, list posts, and simulated post create/update/delete requests. Bruno docs: [getting started](https://docs.usebruno.com/introduction/getting-started.md), [CLI quick start](https://docs.usebruno.com/bru-cli/quick-start.md), [Bru format](https://docs.usebruno.com/bru-lang/overview.md).

## GitHub Actions

`.github/workflows/api-tests.yml` runs two independent jobs for pushes and pull requests to `main`/`master`, on an hourly schedule (`0 * * * *`), and for manual dispatch. GitHub scheduled workflows run from the repository's default branch; the first scheduled run can be delayed by GitHub during periods of high load.

- **Maven / TestNG / Cucumber:** runs the Java API suite on JDK 17, generates Allure and Extent reports, and uploads test result artifacts.
- **Bruno:** runs both collection formats using the Bruno CLI on Node.js 22 and uploads their JUnit reports.
- The additional daily schedule (`30 4 * * *`) runs at **10:00 AM India Standard Time**. It creates a consolidated email report listing each Java/TestNG, Cucumber and Bruno case with pass/fail/skipped status and failure details, and attaches the underlying reports.

To enable email delivery, add these in **GitHub repository Settings ? Secrets and variables ? Actions**. Set `REPORT_EMAIL_TO` as a repository variable to a comma-separated peer list, and add secrets `REPORT_EMAIL_FROM`, `SMTP_SERVER`, `SMTP_USERNAME`, and `SMTP_PASSWORD`; optionally set `SMTP_PORT` (defaults to 587). Use an SMTP app password where the mail provider requires one. Secrets are not stored in this repository. Until configured, the daily report is still generated and uploaded as a workflow artifact, but no email is sent.

Find reports under the completed workflow's **Artifacts** section. If you change the API target or use private test credentials in CI, configure GitHub repository variables/secrets and pass them to the relevant job; do not commit secrets.

## Project layout

```text
src/main/java/com/poc/framework/       Reusable client, configuration, routes, models and specs
src/test/java/com/poc/tests/           TestNG API tests
src/test/java/com/poc/tests/steps/     Cucumber step definitions
src/test/java/com/poc/tests/reporting/ TestNG Extent report listener
src/test/java/com/poc/tests/models/    Response POJOs for deserialization
src/test/resources/features/           Authentication, product and posts Gherkin scenarios
src/test/resources/data/               JSON-driven TestNG data-provider cases
src/test/resources/                    Test configuration, JSON schemas and Extent settings
scripts/                               Daily test-result email report generator
bruno/dummyjson-poc/                   Bruno collection and local environment
bruno/dummyjson-poc-bru/               Equivalent Bruno .bru collection and environment
.github/workflows/api-tests.yml        Maven and Bruno CI jobs
testng.xml                             Default TestNG suite
pom.xml                                Maven dependencies and plugins
```

## API references

- [DummyJSON authentication](https://dummyjson.com/docs/auth)
- [DummyJSON products](https://dummyjson.com/docs/products)
- [DummyJSON posts](https://dummyjson.com/docs/posts)
- [Bruno CLI](https://docs.usebruno.com/bru-cli/quick-start.md)
