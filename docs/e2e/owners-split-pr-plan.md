# PR Split Plan

Branch naming:
- Foundation branch: `test/owners-foundation`
- Documentation/scenario-only branch: `doc/owners-scenarios`
- Split test branches must use `test/`; do not use `codex/`.
- PR bodies must use the repository PR template when present; otherwise use the structured body skeleton under each PR below.

## PR 1: Owner Creation

Branch: `test/owners-owner-creation`
Test count: 4
Test types: API E2E

| Test No | Scenario | Behavior Statement | Suggested Test File |
| --- | --- | --- | --- |
| 1 | Create a new owner with valid details | A clinic user can create a new owner with valid contact details and open that owner's profile from the creation result. | src/test/java/org/springframework/samples/petclinic/e2e/owners/creation/OwnerCreationE2ETests.java |
| 2 | Reject creation when required owner fields are blank | The system rejects a new owner request with blank required contact fields and does not create a searchable owner. | src/test/java/org/springframework/samples/petclinic/e2e/owners/creation/OwnerCreationValidationE2ETests.java |
| 3 | Reject creation when telephone is not ten digits | The system rejects a new owner request when the telephone number is not exactly ten digits. | src/test/java/org/springframework/samples/petclinic/e2e/owners/creation/OwnerCreationValidationE2ETests.java |
| 4 | Ignore client-supplied owner id during creation | A client cannot choose or overwrite an owner record by sending an owner id in a new-owner request. | src/test/java/org/springframework/samples/petclinic/e2e/owners/creation/OwnerCreationE2ETests.java |

Suggested PR body:

```markdown
## Summary
- Adds backend API E2E automation for owners / Owner Creation.
- This PR is part of the owners backend E2E automation split.

## Scope
- Branch: `test/owners-owner-creation`
- Base branch: `test/owners-foundation`
- Includes: Owner Creation behavior tests
- Excludes: foundation harness/config and other sub-modules

## Test Coverage
- Test count in this PR: 4 backend API E2E execution(s)
- Sub-module(s): Owner Creation
- Scenario source: <valid scenario Markdown/Excel path>
- Behaviors covered:
  - A clinic user can create a new owner with valid contact details and open that owner's profile from the creation result.
  - The system rejects a new owner request with blank required contact fields and does not create a searchable owner.
  - The system rejects a new owner request when the telephone number is not exactly ten digits.
  - A client cannot choose or overwrite an owner record by sending an owner id in a new-owner request.

## Test Design Notes
- Tests use public HTTP/API boundaries and real app/test database execution.
- Tests are self-contained with isolated seed data and cleanup.
- Tests use test-owned records for behavior proof unless documented public reference data is required.
- Assertions target user/API-consumer-visible behavior, not implementation internals.
- Given/When/Then steps are visible in the test code and Allure report.

## Verification
- Backend E2E command: `<command>`
- Result: tests=<N>, failures=<N>, errors=<N>, skipped=<N>
- Merge-union branch: `test/owners-merge-verify`
- Merge-union result: <passed / blocker>
- Behavior assertion review: <passed / findings>

## Allure Report
- Allure results: `<path>`
- Allure report: `<path-or-link>`
- Report open/render check: <passed / blocker>
- Test information check: <Given/When/Then visible / blocker>

## Known App Issues / Notes
- <none, or list known product behavior>

## Review And Merge Guidance
- Review order: foundation first, then this PR.
- This PR targets `test/owners-foundation` so reviewers see only Owner Creation.
- After foundation merges, retarget this PR to the target branch if needed.
- Expected conflicts: <none / list>

## Checklist
- [ ] PR description follows this template.
- [ ] No production code changes, or changes are explicitly justified.
- [ ] Tests assert behavior, not raw implementation details.
- [ ] Tests avoid fixed demo seed ids and exact fixture values unless documented as public reference data.
- [ ] Tests prove the behavior named in each test.
- [ ] Allure report opens and shows Given/When/Then test information.
- [ ] Merge-union verification completed or blocker documented.
```

## PR 2: Owner Details

Branch: `test/owners-owner-details`
Test count: 2
Test types: API E2E

| Test No | Scenario | Behavior Statement | Suggested Test File |
| --- | --- | --- | --- |
| 9 | Open owner profile by id | Opening an owner profile by id shows the requested owner's contact details and does not show another owner's details. | src/test/java/org/springframework/samples/petclinic/e2e/owners/details/OwnerDetailsE2ETests.java |
| 10 | Open a missing owner profile | Opening an owner profile for an id that does not exist returns a public not-found response instead of a generic server error. | src/test/java/org/springframework/samples/petclinic/e2e/owners/details/OwnerDetailsErrorE2ETests.java |

Suggested PR body:

```markdown
## Summary
- Adds backend API E2E automation for owners / Owner Details.
- This PR is part of the owners backend E2E automation split.

## Scope
- Branch: `test/owners-owner-details`
- Base branch: `test/owners-foundation`
- Includes: Owner Details behavior tests
- Excludes: foundation harness/config and other sub-modules

## Test Coverage
- Test count in this PR: 2 backend API E2E execution(s)
- Sub-module(s): Owner Details
- Scenario source: <valid scenario Markdown/Excel path>
- Behaviors covered:
  - Opening an owner profile by id shows the requested owner's contact details and does not show another owner's details.
  - Opening an owner profile for an id that does not exist returns a public not-found response instead of a generic server error.

## Test Design Notes
- Tests use public HTTP/API boundaries and real app/test database execution.
- Tests are self-contained with isolated seed data and cleanup.
- Tests use test-owned records for behavior proof unless documented public reference data is required.
- Assertions target user/API-consumer-visible behavior, not implementation internals.
- Given/When/Then steps are visible in the test code and Allure report.

## Verification
- Backend E2E command: `<command>`
- Result: tests=<N>, failures=<N>, errors=<N>, skipped=<N>
- Merge-union branch: `test/owners-merge-verify`
- Merge-union result: <passed / blocker>
- Behavior assertion review: <passed / findings>

## Allure Report
- Allure results: `<path>`
- Allure report: `<path-or-link>`
- Report open/render check: <passed / blocker>
- Test information check: <Given/When/Then visible / blocker>

## Known App Issues / Notes
- <none, or list known product behavior>

## Review And Merge Guidance
- Review order: foundation first, then this PR.
- This PR targets `test/owners-foundation` so reviewers see only Owner Details.
- After foundation merges, retarget this PR to the target branch if needed.
- Expected conflicts: <none / list>

## Checklist
- [ ] PR description follows this template.
- [ ] No production code changes, or changes are explicitly justified.
- [ ] Tests assert behavior, not raw implementation details.
- [ ] Tests avoid fixed demo seed ids and exact fixture values unless documented as public reference data.
- [ ] Tests prove the behavior named in each test.
- [ ] Allure report opens and shows Given/When/Then test information.
- [ ] Merge-union verification completed or blocker documented.
```

## PR 3: Owner Search

Branch: `test/owners-owner-search`
Test count: 4
Test types: API E2E

| Test No | Scenario | Behavior Statement | Suggested Test File |
| --- | --- | --- | --- |
| 5 | Search by last name when exactly one owner matches | Searching by a last-name prefix that matches exactly one owner opens that owner's profile. | src/test/java/org/springframework/samples/petclinic/e2e/owners/search/OwnerSearchE2ETests.java |
| 6 | Search by last-name prefix when multiple owners match | Searching by a last-name prefix that matches multiple owners returns an owner list containing the matching owners and excluding nonmatching test-owned owners. | src/test/java/org/springframework/samples/petclinic/e2e/owners/search/OwnerSearchE2ETests.java |
| 7 | Search with no matching owners | Searching for a last-name prefix with no matching owner keeps the user on the find owners page with a not-found validation message. | src/test/java/org/springframework/samples/petclinic/e2e/owners/search/OwnerSearchE2ETests.java |
| 8 | Paginate broad owner search results | A broad owner search returns paginated owner results so users can move between result pages without losing owner records. | src/test/java/org/springframework/samples/petclinic/e2e/owners/search/OwnerSearchPaginationE2ETests.java |

Suggested PR body:

```markdown
## Summary
- Adds backend API E2E automation for owners / Owner Search.
- This PR is part of the owners backend E2E automation split.

## Scope
- Branch: `test/owners-owner-search`
- Base branch: `test/owners-foundation`
- Includes: Owner Search behavior tests
- Excludes: foundation harness/config and other sub-modules

## Test Coverage
- Test count in this PR: 4 backend API E2E execution(s)
- Sub-module(s): Owner Search
- Scenario source: <valid scenario Markdown/Excel path>
- Behaviors covered:
  - Searching by a last-name prefix that matches exactly one owner opens that owner's profile.
  - Searching by a last-name prefix that matches multiple owners returns an owner list containing the matching owners and excluding nonmatching test-owned owners.
  - Searching for a last-name prefix with no matching owner keeps the user on the find owners page with a not-found validation message.
  - A broad owner search returns paginated owner results so users can move between result pages without losing owner records.

## Test Design Notes
- Tests use public HTTP/API boundaries and real app/test database execution.
- Tests are self-contained with isolated seed data and cleanup.
- Tests use test-owned records for behavior proof unless documented public reference data is required.
- Assertions target user/API-consumer-visible behavior, not implementation internals.
- Given/When/Then steps are visible in the test code and Allure report.

## Verification
- Backend E2E command: `<command>`
- Result: tests=<N>, failures=<N>, errors=<N>, skipped=<N>
- Merge-union branch: `test/owners-merge-verify`
- Merge-union result: <passed / blocker>
- Behavior assertion review: <passed / findings>

## Allure Report
- Allure results: `<path>`
- Allure report: `<path-or-link>`
- Report open/render check: <passed / blocker>
- Test information check: <Given/When/Then visible / blocker>

## Known App Issues / Notes
- <none, or list known product behavior>

## Review And Merge Guidance
- Review order: foundation first, then this PR.
- This PR targets `test/owners-foundation` so reviewers see only Owner Search.
- After foundation merges, retarget this PR to the target branch if needed.
- Expected conflicts: <none / list>

## Checklist
- [ ] PR description follows this template.
- [ ] No production code changes, or changes are explicitly justified.
- [ ] Tests assert behavior, not raw implementation details.
- [ ] Tests avoid fixed demo seed ids and exact fixture values unless documented as public reference data.
- [ ] Tests prove the behavior named in each test.
- [ ] Allure report opens and shows Given/When/Then test information.
- [ ] Merge-union verification completed or blocker documented.
```

## PR 4: Owner Update

Branch: `test/owners-owner-update`
Test count: 3
Test types: API E2E

| Test No | Scenario | Behavior Statement | Suggested Test File |
| --- | --- | --- | --- |
| 11 | Update an existing owner with valid contact details | A clinic user can update an existing owner's contact details and see the updated details on that owner's profile. | src/test/java/org/springframework/samples/petclinic/e2e/owners/update/OwnerUpdateE2ETests.java |
| 12 | Reject update when required or telephone fields are invalid | The system rejects invalid owner updates and preserves the owner's previous valid contact details. | src/test/java/org/springframework/samples/petclinic/e2e/owners/update/OwnerUpdateValidationE2ETests.java |
| 13 | Ignore client-supplied owner id during update | A client cannot update a different owner by sending a different owner id in an update request. | src/test/java/org/springframework/samples/petclinic/e2e/owners/update/OwnerUpdateE2ETests.java |

Suggested PR body:

```markdown
## Summary
- Adds backend API E2E automation for owners / Owner Update.
- This PR is part of the owners backend E2E automation split.

## Scope
- Branch: `test/owners-owner-update`
- Base branch: `test/owners-foundation`
- Includes: Owner Update behavior tests
- Excludes: foundation harness/config and other sub-modules

## Test Coverage
- Test count in this PR: 3 backend API E2E execution(s)
- Sub-module(s): Owner Update
- Scenario source: <valid scenario Markdown/Excel path>
- Behaviors covered:
  - A clinic user can update an existing owner's contact details and see the updated details on that owner's profile.
  - The system rejects invalid owner updates and preserves the owner's previous valid contact details.
  - A client cannot update a different owner by sending a different owner id in an update request.

## Test Design Notes
- Tests use public HTTP/API boundaries and real app/test database execution.
- Tests are self-contained with isolated seed data and cleanup.
- Tests use test-owned records for behavior proof unless documented public reference data is required.
- Assertions target user/API-consumer-visible behavior, not implementation internals.
- Given/When/Then steps are visible in the test code and Allure report.

## Verification
- Backend E2E command: `<command>`
- Result: tests=<N>, failures=<N>, errors=<N>, skipped=<N>
- Merge-union branch: `test/owners-merge-verify`
- Merge-union result: <passed / blocker>
- Behavior assertion review: <passed / findings>

## Allure Report
- Allure results: `<path>`
- Allure report: `<path-or-link>`
- Report open/render check: <passed / blocker>
- Test information check: <Given/When/Then visible / blocker>

## Known App Issues / Notes
- <none, or list known product behavior>

## Review And Merge Guidance
- Review order: foundation first, then this PR.
- This PR targets `test/owners-foundation` so reviewers see only Owner Update.
- After foundation merges, retarget this PR to the target branch if needed.
- Expected conflicts: <none / list>

## Checklist
- [ ] PR description follows this template.
- [ ] No production code changes, or changes are explicitly justified.
- [ ] Tests assert behavior, not raw implementation details.
- [ ] Tests avoid fixed demo seed ids and exact fixture values unless documented as public reference data.
- [ ] Tests prove the behavior named in each test.
- [ ] Allure report opens and shows Given/When/Then test information.
- [ ] Merge-union verification completed or blocker documented.
```
