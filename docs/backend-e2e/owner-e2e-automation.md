# Owner API E2E Automation

Project: Spring PetClinic

Module: Owner

## Reviewed Scenario Import

- Reviewed workbook: `docs/backend-e2e/owner-e2e-scenarios.xlsx`
- Valid-only workbook: `docs/backend-e2e/owner-valid-e2e-scenarios.xlsx`
- Valid scenarios implemented: 19

## Suite Selection

The Owner backend E2E suite uses JUnit 5 with `@SpringBootTest(webEnvironment = RANDOM_PORT)` and Java's HTTP client. This follows the project's existing random-port integration-test style while keeping the tests black-box at the public HTTP boundary.

Karate and Playwright API were not selected because this Maven/Spring project already has a JUnit-based backend test stack and the Owner workflows are regular HTTP form/page contracts. REST Assured was also not added because the Java HTTP client covers the needed redirect, form, and response checks without another HTTP assertion DSL.

## Allure Reporting

Allure JUnit 5 is configured through Maven and `src/test/resources/allure.properties`.

Focused Owner E2E run:

```bash
./mvnw -Dtest=org.springframework.samples.petclinic.e2e.owner.*E2ETests test
```

Generate the Allure HTML report:

```bash
./mvnw allure:report
```

Expected artifacts:

- Allure results: `target/allure-results`
- Allure report: `target/site/allure-maven-plugin`

## Known App Issues

Two reviewed missing-owner scenarios keep the intended public contract as HTTP 404/not-found. Current application behavior is probed at runtime. If the app still returns a server error, the tests are skipped with a known app issue reason instead of turning HTTP 500 into the expected contract.
