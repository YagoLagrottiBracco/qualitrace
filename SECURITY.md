# Security policy

QualiTrace is a study and portfolio project. It is not deployed to production and holds no real data: every seed and fixture is fictitious.

## Reporting a vulnerability

Please report vulnerabilities privately, through GitHub's [private vulnerability reporting](https://github.com/YagoLagrottiBracco/qualitrace/security/advisories/new), and not in a public issue. Include the affected component, the steps to reproduce the problem and the impact you expect.

Fixes are released from a `hotfix/*` branch, as described in [ADR-0015](docs/architecture/adr/0015-commit-branch-and-release-conventions.md), and credited in the changelog unless you prefer otherwise.

## Supported versions

Only the latest release on `main` receives fixes.

## Practices in this repository

- No secrets in the repository: `.env.example` holds placeholders only, and secrets come from environment variables.
- Dependencies are pinned and updated as described in [ADR-0002](docs/architecture/adr/0002-verified-versions-and-update-policy.md). Dependabot, Trivy and OSV-Scanner arrive in phase 1.
