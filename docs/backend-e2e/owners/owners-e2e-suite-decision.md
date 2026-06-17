# Owners Backend E2E Suite Decision

Project: Spring PetClinic

Module: owners

## Selected Harness

Use a Maven `e2e` profile with JUnit 5, Spring Boot `@SpringBootTest(webEnvironment = RANDOM_PORT)`, Java HTTP client requests, and Allure JUnit 5 reporting.

## Why This Fit

Spring PetClinic already has full HTTP integration tests that run the application on a random port. Spring Boot documents `RANDOM_PORT` as a real web environment with an embedded server, which matches the black-box boundary required for these owner workflows. The owners module is server-rendered Spring MVC, so the observable contract is HTTP status, redirects, form posts, rendered HTML, and follow-up pages rather than JSON response bodies.

REST Assured is a strong JVM API choice for REST services, but adding it here would mostly wrap simple HTML form submissions and string assertions. The Java HTTP client keeps the suite small, explicit, and portable while still driving the application exclusively over public HTTP URLs.

Allure is wired through the Maven `e2e` profile so E2E runs produce `target/allure-results` and can generate `target/allure-report`.

## Commands

```bash
./mvnw -Pe2e clean test
./mvnw -Pe2e allure:report
```
