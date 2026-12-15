# CI/CD

QualiTrace's continuous integration runs on GitHub Actions, in [`.github/workflows/ci.yml`](../../.github/workflows/ci.yml). Its jobs call the same Taskfile tasks as a developer's machine ([ADR-0003](../architecture/adr/0003-monorepo-layout-and-taskfile.md)), so a green `task verify` locally and a green CI agree. Delivery, meaning image publishing and deployment, arrives in phase 8.

## When it runs

- On every pull request, whatever its target branch.
- On every push to `main` and `develop`, which receive changes only through pull requests ([ADR-0015](../architecture/adr/0015-commit-branch-and-release-conventions.md)).
- By hand, from the Actions tab (`workflow_dispatch`).

A new push to a pull request cancels the run still in progress for it. Runs on `main` and `develop` are never cancelled.

## Jobs

The jobs run in parallel, on GitHub's Ubuntu 26.04 runner.

| Job | What it runs |
| --- | --- |
| Commit messages | `scripts/commit_msg_check.py` on every commit of the pull request: the Conventional Commits format, the types and scopes of ADR-0015, and the length of the summary. Pull requests only. |
| Docs and repository tooling | `task docs:check`, `task docs:lint` (markdownlint-cli2) and `task ci:lint` (actionlint, with ShellCheck), then Ruff, mypy and the tests on the scripts in `scripts/` |
| Java | Formatting, compilation with Error Prone, the ArchUnit tests, then the unit and integration tests of the gateway, Traceability and Quality. The test reports are kept when a test fails. After a change to the build files, the job saves the Gradle dependencies for the image builds. |
| Python | Ruff, mypy, import-linter and the unit tests of Knowledge |
| Web app and Storybook | Prettier, ESLint, the type check, the Atomic Design boundaries, the Vitest tests, the production build and the static Storybook, which is kept as an artifact for seven days |
| Images, local stack and image scan | `task up`: it builds the four service images, the JVM ones from the Gradle dependencies that the Java job saved, starts the `core` profile and waits for every health check (the gate of phase 1). Then Trivy scans the service images. The container logs are kept when the job fails. |
| Dependency, secret and configuration scan | Trivy scans the lockfiles for vulnerabilities, the Dockerfiles for misconfigurations and the whole repository for secrets. OSV-Scanner checks the lockfiles against the OSV database. |
| CI OK | Fails unless every other job succeeded or was skipped. Branch protection requires this one check, so adding a job never needs a settings change. |

The scans fail the build on high and critical findings. The vulnerability scans count only the vulnerabilities that already have a fixed version: the others cannot be acted on, and Dependabot raises them when a fix appears. The [runbook](runbook.md#trivy-fails-the-image-scan-in-ci) explains what to do when a scan fails.

The Java services have no lockfile: the version catalog pins their direct dependencies, and the Spring Boot BOM the rest. The repository scans therefore do not see the Java libraries. The image scan does, because Trivy reads the JARs inside the images.

## Dependencies of the JVM image builds

Every runner starts with empty caches. On its own, each run would download every library and plugin of the three JVM services to build their images, and one run of phase 1 met the rate limit of Maven Central that way ([runbook](runbook.md#a-jvm-image-build-fails-in-ci-received-status-code-429-from-server-too-many-requests)). The Java job downloads the same dependencies anyway, so the image builds use its copy ([ADR-0021](../architecture/adr/0021-gradle-dependencies-of-ci-image-builds.md)):

1. **Look up.** Before its build, the Java job checks whether the GitHub Actions cache already holds the dependencies of the current build files: the version catalog, the wrapper properties and the `*.gradle.kts` files.
2. **Save.** If it does not, and the build passes, the job saves the `modules-2` folder of its Gradle cache, without Gradle's lock files.
3. **Restore.** The stack job restores that entry or, after a change to the build files, the newest older one. It imports the folder as the image `qualitrace-gradle-dependencies:ci`, and sets `GRADLE_DEPENDENCIES` to that name.
4. **Build.** The JVM builds mount the image as Gradle's read-only dependency cache and download only what it lacks. Where the variable is not set, as on a developer's machine, they build as usual.

The step "Restore the Gradle dependencies that the Java job saved" of the stack job names the key it restored, or says that it found none. To throw the saved entries away, list them with `gh cache list --key gradle-dependencies-` and delete each one with `gh cache delete <id>`.

## Security of the workflow

- The workflow's token can only read the repository (`permissions: contents: read`), and the checkout does not keep the token in the Git configuration.
- Every action is pinned to a commit SHA, with its version in a comment, so a moved tag cannot change what runs. [ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md#continuous-integration) records the versions.
- The workflow uses no secrets, so pull requests from forks and from Dependabot run the same checks.
- Only a run on `develop` saves cache entries that every branch can read. An entry saved by a pull request is visible to that pull request only, so a pull request cannot change the dependencies that other branches build from.
- The Gradle setup uses the open-source "basic" cache provider of `setup-gradle`. Its default provider is proprietary, under separate terms.

## Dependabot

[`.github/dependabot.yml`](../../.github/dependabot.yml) checks every ecosystem once a week: GitHub Actions, Gradle (the version catalog, the `build-logic` build and the wrapper), npm, uv, the Dockerfiles, the Compose file and the pre-commit hooks.

- Each ecosystem gets one pull request for its minor and patch updates, and another for its major updates, which [ADR-0002](../architecture/adr/0002-verified-versions-and-update-policy.md) reviews one by one.
- Security updates come right away, grouped per ecosystem as well.
- Version updates wait three days after a release (the cooldown), which keeps a hijacked release out of the first wave. Security updates do not wait.
- Every pull request title, and so every commit, reads like `build(deps): bump the npm group in /apps/web with 3 updates`, or `ci(deps): …` for the actions, which passes the commit message check.

Dependabot reads its configuration from the repository's default branch, and opens its pull requests against that branch. The default branch is `develop` ([amendment A11](../spec/amendments.md#2026-12-15-phase-1-gate)), so Dependabot's updates, security updates included, reach `main` through a release, like any other change.

Some versions are outside Dependabot's reach and are updated by hand, together with ADR-0002: the Task, uv and Trivy versions that `ci.yml` installs, the pre-commit version in `Taskfile.yml`, the runner image, `apps/web/.nvmrc` and `services/knowledge/.python-version`.

## Run the checks locally

| CI job | Local command |
| --- | --- |
| Commit messages | `task setup` installs the same check as a Git hook. For a range of commits: `uv run --no-project --python '>=3.12' scripts/commit_msg_check.py --range origin/develop..HEAD` |
| Docs, Java, Python and web | `task verify` runs them all; `task docs:check`, `task docs:lint`, `task ci:lint`, `task java:test:unit` and the other tasks run one part |
| Local stack | `task up` |

The scanners run from their container images, at the versions CI uses. A named volume keeps their databases between runs. To scan an image that `task up` built:

```bash
docker run --rm -v qualitrace-trivy-cache:/root/.cache -v /var/run/docker.sock:/var/run/docker.sock \
  aquasec/trivy:0.77.0 image --scanners vuln --severity HIGH,CRITICAL --ignore-unfixed \
  qualitrace-traceability:latest
```

CI scans a clean checkout. Export the current commit before scanning the repository, so that `node_modules`, the virtual environment, the build outputs and `.env` stay out of the scan:

```bash
mkdir -p /tmp/qualitrace-scan && git archive HEAD | tar -x -C /tmp/qualitrace-scan
docker run --rm -v qualitrace-trivy-cache:/root/.cache -v /tmp/qualitrace-scan:/src:ro \
  aquasec/trivy:0.77.0 fs --scanners vuln,secret,misconfig --severity HIGH,CRITICAL --ignore-unfixed /src
docker run --rm -v /tmp/qualitrace-scan:/src:ro \
  ghcr.io/google/osv-scanner:v2.7.1 scan source --recursive /src
```

The Markdown and workflow linters of the docs job run on every file with `task docs:lint` and `task ci:lint`, and on the files of each commit through the Git hooks ([ADR-0020](../architecture/adr/0020-markdown-and-workflow-linting.md)).

## Delivery

There is no delivery pipeline yet. Releases follow gitflow by hand, as the [contribution guide](../../CONTRIBUTING.md#releases) describes: a release branch, a tag on `main`, and the merge back into `develop`. Phase 8 adds image publishing, with an image scan before each push.
