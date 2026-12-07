# Definition of Done

An issue is considered **Done** when all of the following criteria are met:

## Code & Review
- [ ] Implementation covers all the requirements described in the story.
- [ ] A Pull Request (PR) has been opened for the issue
- [ ] The PR has received **at least 2 approvals** from team members
- [ ] No unresolved review comments remain

## Quality & Testing
- [ ] All **SonarQube** checks pass (no new bugs, vulnerabilities, or code smells)
- [ ] **Unit tests** are written and cover the new/changed functionality
- [ ] All existing and new tests pass in CI
- [ ] The test coverage has to be above 80% for the changed code

## Deployment & Verification
- [ ] The feature/fix is **deployed to the Dev environment**
- [ ] Functionality has been **manually verified** in Dev

## Documentation
- [ ] Relevant documentation has been **updated** (API docs, README, internal wiki, etc.)
- [ ] Any new environment variables or configuration changes are documented

---

> A PR may not be merged and an issue may not be closed until every item above is checked off.