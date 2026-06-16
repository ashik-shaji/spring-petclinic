# Owners Backend E2E PR Split Plan

Base branch: `main`

## Foundation PR

Branch: `test/owners-foundation`

Scope:
- Maven and Gradle Allure dependency wiring
- Allure results configuration
- Shared Owners E2E HTTP support
- Reviewed Owners scenario artifacts

Test count:
- 0 backend E2E executions

Review / merge guidance:
- Merge this first.
- Test PRs target this branch so their diffs show only behavior coverage.

## PR 1: Owner Registration And Search

Branch: `test/owners-registration-search`
Base branch: `test/owners-foundation`
Test count: 10

Scope:
- New owner form access
- Valid owner creation
- Owner creation validation
- Submitted owner id handling during creation
- Search form access
- Search all owners
- Search by owner last-name prefix
- Search with no matches

Test file:
- `src/test/java/org/springframework/samples/petclinic/owner/e2e/OwnerRegistrationAndSearchE2ETests.java`

## PR 2: Owner Lookup And Update

Branch: `test/owners-lookup-update`
Base branch: `test/owners-foundation`
Test count: 9

Scope:
- Search by unique last name
- Search by shared last name
- Owner details
- Missing owner details
- Edit form access
- Valid owner update
- Invalid owner update
- Submitted owner id handling during update
- Missing owner edit form

Test file:
- `src/test/java/org/springframework/samples/petclinic/owner/e2e/OwnerLookupAndUpdateE2ETests.java`

## Merge-Union Verification

After creating the split branches:

1. Start from `main`.
2. Merge `test/owners-foundation`.
3. Merge `test/owners-registration-search`.
4. Merge `test/owners-lookup-update`.
5. Run the full Owners backend E2E suite.
6. Generate the Allure HTML report.

Expected final count:
- Backend API E2E: 19 tests, 0 failures, 0 errors, 0 skipped.
