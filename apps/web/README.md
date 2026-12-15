# Web app

QualiTrace's single-page application: Angular with standalone components, signals and zoneless change detection, styled with Tailwind CSS, with its design system documented in Storybook ([ADR-0009](../../docs/architecture/adr/0009-frontend-stack-angular-tailwind-storybook.md)).

Phase 1 delivers the workspace: Angular with Tailwind configured, the lint and boundary rules, the test runner, and Storybook with a first component, the button atom. Phase 6 builds the screens and the sign-in with Keycloak.

## Structure

```text
src/app/
  core/         authentication, HTTP interceptors, guards and configuration (phase 6)
  shared/ui/    the design system, in Atomic Design levels:
    atoms/        the smallest components, such as the button
    molecules/    groups of atoms
    organisms/    sections built from molecules and atoms
    templates/    page layouts
  features/     the screens of traceability, quality and the assistant (phase 6)
```

`shared/ui` knows nothing about the domain. Each Atomic Design level imports only its own level and the levels below it, and `shared/ui` imports nothing from `features` or `core` (amendment A5). eslint-plugin-boundaries fails the build on any violation.

Design tokens, such as colors, spacing and type, live in the `@theme` block of [`src/styles.css`](src/styles.css). Components choose their variants through typed inputs, not by joining class strings.

## Commands

Node.js 26.15.0 is required: `.nvmrc` names it, and npm refuses a version outside `^26.15.0`. Each task installs the locked dependencies first, when `package-lock.json` has changed.

| Command                | What it does                                                                                            |
| ---------------------- | ------------------------------------------------------------------------------------------------------- |
| `task web:serve`       | Serves the app on <http://localhost:4200>, rebuilt on every change                                      |
| `task storybook`       | Serves Storybook on <http://localhost:6006>                                                             |
| `task web:test:unit`   | Runs the unit tests with Vitest, in jsdom, with Testing Library                                         |
| `task web:lint`        | Checks the formatting (Prettier) and the lint rules (ESLint, with angular-eslint and typescript-eslint) |
| `task web:typecheck`   | Compiles the app with its templates, and type-checks the tests and the stories                          |
| `task web:arch`        | Checks the Atomic Design boundaries                                                                     |
| `task web:build`       | Builds the app for production into `dist/`                                                              |
| `task storybook:build` | Builds the static Storybook into `storybook-static/`                                                    |

## Components

| Component | Level | Usage                                                                                                                                    |
| --------- | ----- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| Button    | Atom  | `<button qtButton variant="secondary">Cancel</button>`: the `primary` or `secondary` variant, and the native `type`, `button` by default |

Each component has a story for each state, and Storybook's accessibility addon runs axe on every story. The phase 1 stories had no axe violation against WCAG 2.2 AA.

## Tests

The component tests render through Testing Library and query by role and accessible name, as a user would. The first test of each component spec takes longer than the 200 ms rule allows, which the [testing strategy](../../docs/testing/strategy.md#exceptions-to-the-200-ms-rule) records.
