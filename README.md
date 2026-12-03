# REST Assured API Automation POC

A Java 17+, Maven, TestNG and REST Assured API automation example. It includes a Bruno collection for running the same live API flows manually or from CI, GitHub Actions pipelines, and Allure reporting.

## Live API examples

The default test suite uses [DummyJSON](https://dummyjson.com/docs), a public sample API:

- Login and fetch the authenticated user profile with a bearer token.
- Search the product catalog.
- List posts and exercise create, update and delete responses.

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

- **Maven / TestNG:** runs the Java API suite on JDK 17, generates an Allure report, and uploads it as an artifact.
- **Bruno:** runs both collection formats using the Bruno CLI on Node.js 22 and uploads their JUnit reports.

Find reports under the completed workflow's **Artifacts** section. If you change the API target or use private test credentials in CI, configure GitHub repository variables/secrets and pass them to the relevant job; do not commit secrets.

## Project layout

```text
src/main/java/com/poc/framework/       Reusable client, configuration, routes, models and specs
src/test/java/com/poc/tests/           TestNG API tests
src/test/resources/                    Test configuration and JSON schema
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
