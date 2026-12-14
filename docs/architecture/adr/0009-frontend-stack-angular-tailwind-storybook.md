---
status: accepted
date: 2026-12-14
decision-makers: project owner (Atomic Design, amendment A5); Claude Code, on the owner's delegation (the rest, amendment A6)
---

# ADR-0009: Frontend stack with Angular, Tailwind CSS, Storybook and Atomic Design

## Context and Problem Statement

The web app (master prompt §5.4) is an Angular single-page application, styled with Tailwind CSS, with a design system documented in Storybook (§4). The master prompt leaves several choices open: the unit test runner ("verify which runner is the default"), how Storybook builds the components, and how the design system is organized and its boundaries enforced. The owner asked for Atomic Design in the design system ([amendment A5](../../spec/amendments.md)).

Which tools and which structure does the web app use?

## Decision Drivers

- The current stable versions and the Angular CLI's defaults, so that the official guides apply as written (amendment A6).
- One test runner for the unit tests and for the Storybook interaction tests (§4 names addon-vitest).
- Design tokens in Tailwind's `@theme`, and no loose CSS in components (§4 and §8.4).
- Boundaries enforced by tooling: `shared/ui` never imports from `features` (§3.2), and each Atomic Design level imports only the levels below it.
- Accessibility checks in Storybook, for WCAG 2.2 AA (§5.5).

## Considered Options

- Unit test runner: (a) Vitest, through the Angular CLI's `unit-test` builder; (b) Karma with Jasmine; (c) Jest.
- Storybook framework: (a) `@storybook/angular-vite`, which builds with Vite; (b) `@storybook/angular`, which builds with webpack.
- Design system structure: (a) Atomic Design levels in `shared/ui`; (b) a flat `shared/ui` folder.

## Decision Outcome

Chosen options: **Vitest**, **`@storybook/angular-vite`** and **Atomic Design levels**, in this stack:

- **Angular 22**, with standalone components, signals, the native control flow and zoneless change detection. Generated components use `OnPush` and have no stylesheet. TypeScript runs with `strict` and `noUncheckedIndexedAccess`, and the Angular compiler with strict templates.
- **Vitest**, the default runner of `ng new`, through the `@angular/build:unit-test` builder, with jsdom and Testing Library for Angular.
- **Tailwind CSS 4** through PostCSS, as `ng new --style tailwind` sets it up. Design tokens live in `@theme`, in `src/styles.css`.
- **Storybook 11** with the `@storybook/angular-vite` framework, the accessibility addon, which runs axe, and the docs addon. Its Vite build lets `@storybook/addon-vitest` run the stories as Vitest tests in phase 6.
- **ESLint**, with angular-eslint and typescript-eslint, plus **eslint-plugin-boundaries** for the dependency rules. **Prettier** formats the code.
- **Atomic Design** in `src/app/shared/ui`, with four levels: `atoms`, `molecules`, `organisms` and `templates`. Pages are feature routes in `src/app/features`. A level imports only the levels below it, and `shared/ui` imports nothing from `features` or `core`.
- **npm** ([ADR-0003](0003-monorepo-layout-and-taskfile.md)) and **Node.js 26**, the newest LTS release, pinned in `apps/web/.nvmrc`.

### Consequences

- Good, because the app follows the Angular CLI's defaults, so the official guides apply as written.
- Good, because Vitest runs the unit tests now and, from phase 6, the stories, with one configuration style.
- Good, because a boundary violation fails `task arch` instead of reaching a review.
- Bad, because `@storybook/angular-vite` compiles Angular through Analog's Vite plugin, a community project, and not through the Angular CLI's build. In rare cases a story can compile differently from the app.
- Bad, because TypeScript stays on 6.0: Angular 22 and typescript-eslint do not support TypeScript 7 yet ([ADR-0002](0002-verified-versions-and-update-policy.md)).
- Neutral, because Atomic Design asks for a decision on every component, the level it belongs to.

### Confirmation

- `task lint` runs ESLint and Prettier, `task typecheck` runs the TypeScript compiler on the app and its tests, `task arch` runs the boundary rules, and `task test:unit` runs Vitest.
- A deliberate import from an atom into a molecule, and from `shared/ui` into `features`, each fail `task arch`. The phase 1 report records this check.

## Pros and Cons of the Options

### Vitest through the Angular CLI

- Good, because `ng new` sets it up by default, it is fast, and Storybook's test addon uses it too.
- Bad, because its default environment, jsdom, is not a real browser. Vitest's browser mode is available when a test needs one.

### Karma with Jasmine

- Good, because many existing Angular projects use it.
- Bad, because the Angular CLI deprecates the choice: `ng new` states that new projects will only get Vitest.

### Jest

- Good, because it is widely known.
- Bad, because `ng new` does not offer it, and the stories would still need Vitest.

### @storybook/angular-vite

- Good, because it builds with Vite, which is fast and which `@storybook/addon-vitest` requires.
- Bad, because it depends on Analog's Vite plugin for Angular.

### @storybook/angular

- Good, because it builds through the Angular CLI's builders, the long-standing integration.
- Bad, because it builds with webpack, and it cannot run the stories as Vitest tests.

### Atomic Design levels

- Good, because the levels give the team a shared vocabulary and a dependency direction that tooling can check (amendment A5).
- Bad, because the line between two levels, such as a molecule and an organism, sometimes needs a judgment call.

### A flat shared/ui folder

- Good, because it is simpler.
- Bad, because nothing stops a small component from depending on a larger one.

## More Information

- Angular: [Tailwind CSS](https://angular.dev/guide/tailwind) and [unit testing](https://angular.dev/guide/testing).
- [Storybook for Angular](https://storybook.js.org/docs/get-started/frameworks/angular) and Brad Frost's [Atomic Design](https://atomicdesign.bradfrost.com).
- ADR-0010 decides the state management in phase 6.
