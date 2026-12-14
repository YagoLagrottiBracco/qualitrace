## Summary

<!-- What does this change do, and why? A phase pull request links its report in docs/progress/. -->

## Type of change

- [ ] Phase delivery (`feature/fase-N-*` → `develop`)
- [ ] Feature or fix (`feature/*` → `develop`)
- [ ] Release (`release/*` → `main`)
- [ ] Hotfix (`hotfix/*` → `main`)

## Definition of done

- [ ] Tests were written first, and the history shows red, green and refactor commits.
- [ ] Adapters with persistence, messaging or HTTP have integration tests.
- [ ] OpenAPI and JSON Schema contracts are updated and exported.
- [ ] Database changes are new migrations; no applied migration was edited.
- [ ] Documentation is updated: service README, glossary, ADR.
- [ ] `task verify` passes.
- [ ] New use cases have logs, metrics and a trace span.
- [ ] UI: Storybook stories cover every state, with accessibility checks and feature tests.

Tick the items that do not apply and add "n/a" next to them.

## How to verify

<!-- The exact commands a reviewer can run. -->
