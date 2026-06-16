# Owners Backend API E2E PR Split Plan

Target branch: `main`

## Foundation PR

Branch: `test/owners-foundation`

Scope:

- Reviewed and valid-only Owners API E2E scenario artifacts
- Shared full-server HTTP E2E support for the Owners suite

Test count:

- 0 backend E2E test executions

Verification:

- Foundation contains no executable scenario tests.

## Test PR 1: Owner Search And Creation

Branch: `test/owners-search-creation`

Scope:

- Owner Search sub-module
- Owner Creation sub-module

Test count:

- 10 backend E2E test executions

Files:

- `src/test/java/org/springframework/samples/petclinic/e2e/owners/OwnerSearchE2eTests.java`
- `src/test/java/org/springframework/samples/petclinic/e2e/owners/OwnerCreationE2eTests.java`

Verification:

- Expected to pass independently on top of `test/owners-foundation`.

## Test PR 2: Owner Details And Update

Branch: `test/owners-details-update`

Scope:

- Owner Details sub-module
- Owner Update sub-module

Test count:

- 9 backend E2E test executions

Files:

- `src/test/java/org/springframework/samples/petclinic/e2e/owners/OwnerDetailsE2eTests.java`
- `src/test/java/org/springframework/samples/petclinic/e2e/owners/OwnerUpdateE2eTests.java`

Verification:

- Expected to report 1 failing backend E2E test until the reviewed nested pet-field behavior is fixed in application code.

Known failing behavior:

- `OwnerUpdateE2eTests.unexpectedNestedPetFieldsOnOwnerUpdateDoNotChangePetInformation`
- Expected: unexpected nested pet fields in an owner update request should not change the owner's pet information.
- Actual: posting `pets[0].name=RenamedByOwnerE2E` to `/owners/6/edit` renames pet `Max`.

## Merge-Union Verification

Merge order:

1. `test/owners-foundation`
2. `test/owners-search-creation`
3. `test/owners-details-update`

Expected backend E2E result before the product behavior is fixed:

- `tests=19 failures=1 errors=0 skipped=0`

Branch naming:

- All automation branches use `test/`.
- No split branch uses the `codex/` prefix.
