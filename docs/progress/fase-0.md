# Phase 0 report: discovery and domain

Phase 0 models the domain and records the first decisions. It has no production code (§12.1). Its gate is the owner's approval of the glossary and the context map.

## Gate outcome

On 2026-12-14 the owner approved phase 0 and accepted the recommendation of each of the 13 open questions. The [decision log](../domain/invariants.md#decision-log) records the decisions, and amendments [A9 and A10](../spec/amendments.md#2026-12-14-phase-0-gate) record the two that change the master prompt. Three commits applied them after the review: the decision log and the domain documents, the amendments, and this section.

## Delivered

### Domain

- [Glossary](../domain/glossary.md): 58 terms (19 in Traceability, 21 in Quality, 13 in Knowledge, 5 shared), including the 15 mandatory terms of §2.3. Two more terms waited for open decisions; after the gate, the glossary added them as [Pending Release and Positive Release](../domain/glossary.md#traceability).
- [Event storming](../domain/event-storming.md): the big picture of the main flow, then the commands, aggregates, events, policies (P1 to P3) and read models of each context, with 14 hotspots (H1 to H14).
- [Invariants](../domain/invariants.md): the 16 rules of §2.4, each with where it will be enforced and tested, plus [10 implicit rules](../domain/invariants.md#implicit-rules-made-explicit) made explicit (T7 to T11, Q8 to Q11 and K4) and [13 open questions](../domain/invariants.md#open-questions), each with options and a recommendation.

### Architecture

- [Context map](../architecture/context-map.md): the four bounded contexts, their relationships and the integration catalog. The [assessment of the service boundaries](../architecture/context-map.md#why-separate-services) keeps Traceability, Quality and Knowledge as separate services, so no merge is proposed (§2.2).
- ADRs [0001](../architecture/adr/0001-hexagonal-architecture-and-ddd.md), [0002](../architecture/adr/0002-verified-versions-and-update-policy.md) and [0003](../architecture/adr/0003-monorepo-layout-and-taskfile.md), as phase 0 requires, plus [0015](../architecture/adr/0015-commit-branch-and-release-conventions.md), brought forward because its rules apply from the first commit. A MADR [template](../architecture/adr/template.md) and an [index](../architecture/adr/README.md) complete the set.

### Repository

- A public GitHub repository with a [README](../../README.md) that opens with a Portuguese summary, an [MIT license](../../LICENSE), a [contribution guide](../../CONTRIBUTING.md), a [security policy](../../SECURITY.md), a [changelog](../../CHANGELOG.md), and [pull request](../../.github/pull_request_template.md) and [issue](../../.github/ISSUE_TEMPLATE/) templates.
- The [master prompt](../spec/master-prompt.pt-BR.md), versioned unchanged, and its [amendments](../spec/amendments.md) A1 to A8, which record the kickoff answers. [`CLAUDE.md`](../../CLAUDE.md) points AI-assisted sessions at both.
- Repository settings:
  - `main` and `develop` are protected. Changes arrive only through pull requests, administrators included, and force pushes and deletion are blocked.
  - Merge commits are the only merge method.
  - Dependabot alerts and security updates are on.
  - Secret scanning runs with push protection.
  - Private vulnerability reporting is on.

### Tooling, brought forward from phase 1

- [`Taskfile.yml`](../../Taskfile.yml) with `task verify`, `task test:unit` and `task docs:check`, so phase 0 has an automated gate.
- [`scripts/docs_check.py`](../../scripts/docs_check.py) checks relative links and anchors, ADR statuses and the ADR index, and the glossary's format, size and mandatory terms. It needs only the Python standard library. It was written test-first:
  - red in 5858934, green in 392987e;
  - a missed case, links that wrap an image such as the README badges: red in 1d74dd4, fixed in 7fd8ff4;
  - two characterization tests for ADR front matter in a56771a.
- Task 3.55.0 and uv 0.13.15 are installed on the development machine, as [ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md#verified-versions) records.

## Decisions

| Decision | Record |
| --- | --- |
| Hexagonal architecture and tactical DDD in every service | [ADR-0001](../architecture/adr/0001-hexagonal-architecture-and-ddd.md) |
| Latest stable versions, checked at their source, pinned exactly and updated by Dependabot | [ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md) |
| One monorepo, Task as the single entry point, Gradle with the Kotlin DSL, npm and uv | [ADR-0003](../architecture/adr/0003-monorepo-layout-and-taskfile.md) |
| Gitflow, Conventional Commits, atomic commits and merge commits only. Red commits are exempt only from the test step of `task verify` | [ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md), amendment [A7](../spec/amendments.md) |
| Traceability, Quality and Knowledge stay separate services | [Context map](../architecture/context-map.md#why-separate-services) |
| The Taskfile and the docs check arrive in phase 0 instead of phase 1, so the first gate is automated | This report |

## How to verify manually

Requirements: [Task](https://taskfile.dev) and [uv](https://docs.astral.sh/uv/).

```bash
git clone https://github.com/YagoLagrottiBracco/qualitrace.git
cd qualitrace
git switch --detach v0.1.0
task verify
```

Expected: `Ran 38 tests` and `OK`, then `docs:check passed: 20 Markdown files, 146 relative links, 4 ADRs, 60 glossary terms`.

The TDD cycles of the tooling show in its history:

```bash
git log --oneline --reverse v0.1.0 -- scripts
```

Each commit from the Taskfile on passes `task verify` on its own:

```bash
for c in $(git rev-list --reverse --no-merges 744717c^..v0.1.0); do
  d=$(mktemp -d)
  git archive "$c" | tar -x -C "$d"
  if (cd "$d" && task verify >/dev/null 2>&1); then echo "pass $c"; else echo "FAIL $c"; fi
  rm -rf "$d"
done
```

Expected: `pass` on every line except 1d74dd4, the red commit, which fails only its test step, as ADR-0015 allows.

On GitHub, the Mermaid diagrams should render in the README, the contribution guide, the event storming and the context map.

For the gate, read the [glossary](../domain/glossary.md), then the [context map](../architecture/context-map.md), then the [open questions](../domain/invariants.md#open-questions).

## Metrics

| Metric | Value |
| --- | --- |
| Unit tests of the repository tooling | 38, with Python `unittest` |
| Domain, application, integration, API, architecture, component, contract, end-to-end and load tests | None, because phase 0 has no production code |
| Coverage | 98% of `scripts/docs_check.py`: 189 statements and 80 branches, measured by hand with coverage.py 7.18.0 in branch mode |
| Mutation score | Not applicable, because there is no domain code. Two hand-made mutants confirmed that the tests in a56771a can fail |
| `task verify` duration | 0.3 s on the development machine |
| CI pipeline duration | No pipeline yet: GitHub Actions arrives in phase 1 |
| Commits on the branch | 27 at review time: 18 `docs`, 3 `test`, 2 `chore`, 1 `feat`, 1 `fix`, 1 `build` and 1 `style`. The gate added 3 `docs` commits |

## Known technical debt

- **No CI yet.** The checks run only locally, and branch protection does not require a status check. Phase 1 adds GitHub Actions and makes `task verify` a required check.
- **Scripts without lint or type checks.** Ruff and mypy in strict mode arrive with the Python toolchain in phase 1 and will cover `scripts/` too.
- **Coverage outside `task verify`.** The 98% was measured by hand. Three paths remain untested:
  - the anchor cache hit, which only saves work;
  - an ADR whose front matter never closes;
  - the `__main__` guard, which every `task docs:check` run executes.
- **Approximate anchors.** The docs check approximates GitHub's anchor rules and reads only `#` headings, not underlined (setext) ones. By design, it does not check external links, so it stays offline and deterministic.
- **No Markdown style check.** The editor's markdownlint caught table and heading issues, fixed in 24eec17. Before this report, markdownlint-cli2 0.24.2 ran by hand on every Markdown file except the master prompt, which stays unchanged, with the line-length rule off. It found one deliberate exception: the pull request template starts with a second-level heading, because GitHub shows the pull request title above it. A markdownlint step is not in §4, so it needs an ADR and the owner's approval; it can be proposed in phase 1.

## Questions for the owner

1. **Gate.** Do you approve the [glossary](../domain/glossary.md) and the [context map](../architecture/context-map.md)?
2. **Open questions.** "Accept the recommendations" settles all 13 of the questions below, and any single one can be answered differently. Phase 1 needs none of them. Phase 2 needs OQ-1 to OQ-4.

   | ID | Question | Recommendation | Needed by |
   | --- | --- | --- | --- |
   | [OQ-1](../domain/invariants.md#oq-1-lot-lifecycle) | A lot's first status, and which statuses can be consumed | Positive release: a new lot waits for release, and only released lots are consumed | Phase 2 |
   | [OQ-2](../domain/invariants.md#oq-2-quantity-semantics) | How quantities change | The produced quantity never changes. The available quantity is its own value object and can reach zero | Phase 2 |
   | [OQ-3](../domain/invariants.md#oq-3-operations-that-change-several-lots) | Production steps and recalls change several lots | One local transaction with optimistic locking, recorded as an exception in an ADR | Phase 2 |
   | [OQ-4](../domain/invariants.md#oq-4-lot-code-details) | The parts of the lot code | The system generates it from the plant's local date and a counter per plant and day | Phase 2 |
   | [OQ-5](../domain/invariants.md#oq-5-when-a-nonconformity-opens) | When a nonconformity opens | When the inspection is completed: one per failed critical item | Phase 3 |
   | [OQ-6](../domain/invariants.md#oq-6-initial-severity) | The severity of a new nonconformity | Not assessed until analysis | Phase 3 |
   | [OQ-7](../domain/invariants.md#oq-7-meaning-of-reopened) | What `REOPENED` means | A status of its own on the board, reached by a "not effective" check or by hand | Phase 3 |
   | [OQ-8](../domain/invariants.md#oq-8-verification-and-closing) | Verification and closing | Verification needs every corrective action completed, and closing needs an "effective" check | Phase 3 |
   | [OQ-9](../domain/invariants.md#oq-9-inspection-templates-and-their-items) | Revised inspection templates | Templates get new revisions instead of edits, and each inspection copies its items | Phase 3 |
   | [OQ-10](../domain/invariants.md#oq-10-lots-unknown-to-quality) | Inspecting a lot that Quality has not seen yet | An explicit "lot not known yet" error, with no call to Traceability | Phase 3 |
   | [OQ-11](../domain/invariants.md#oq-11-lot-events-consumed-by-quality) | Lot events consumed by Quality | Also consume `LotReleased`, which amends §5.2. A recall has no automatic effect | Phase 3 |
   | [OQ-12](../domain/invariants.md#oq-12-classification-trigger) | When classification is requested | Automatically when a nonconformity opens, and again on demand | Phases 3 and 5 |
   | [OQ-13](../domain/invariants.md#oq-13-knowledge-details) | Knowledge details | At most 3 model calls, an inclusive threshold, a fixed "not found" text, and only the latest SOP version | Phase 4 |

3. **Commit identity.** Commits use your GitHub noreply address, so your personal email stays out of the public history. Your global Git configuration is unchanged. Is that fine?
4. **License.** The project uses the MIT license, with your GitHub handle as the copyright holder. Keep it?

## Hybrid mode: items awaiting the owner

None: phase 0 has no domain code. The first items arrive in phase 2, with the behaviors and failing tests of the `Lot` aggregate and its value objects.

## Not verified

- The checks ran on Linux, on one machine, and not on macOS or Windows.
- No CI run, since there is no pipeline yet.
- The four Mermaid diagrams were rendered with mermaid-cli 12.2.0, not with GitHub's own renderer.
- External links, such as the badges and the official sources in ADR-0002, were not checked.
- Branch protection was checked through the repository settings in the GitHub API, not by attempting a forbidden push.
- The clean-machine setup of §1 is tested in phase 8.

## After approval

Following [ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md), the pull request is merged into `develop`. Then `release/0.1.0` is cut from `develop`, merged into `main` with the tag `v0.1.0`, and merged back into `develop`. Phase 1 starts on `feature/fase-1-skeleton`.
