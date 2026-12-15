---
status: accepted
date: 2026-12-14
decision-makers: Claude Code, on the owner's delegation (amendment A6)
---

# ADR-0007: Authentication with Keycloak, OIDC and PKCE

## Context and Problem Statement

Identity is a bounded context of its own, upstream of every service, and the master prompt asks for Keycloak instead of a home-grown login (§2.2). It names two clients, `qualitrace-web`, public with PKCE, and `qualitrace-api`, the resource server; five roles; and a realm file in `infra/keycloak/realm-qualitrace.json` (§3.6). Phase 1 imports the realm into the local stack. Phase 5 makes the gateway and the services validate tokens, and phase 6 adds the sign-in to the web app.

How do users sign in, what do the tokens carry, and how do the gateway and the services trust them?

## Decision Drivers

- Standard protocols, OpenID Connect and OAuth 2, and no password ever handled by QualiTrace's code.
- The browser app holds no client secret.
- The roles of §3.6 reach the services inside the token, so authorization needs no extra call.
- A token is accepted only by the API it was issued for.
- One issuer, whether a token is checked by the browser or by a service on the Docker network.
- The local realm comes from a versioned file that holds no secret.

## Considered Options

- Sign-in of the web app: (a) the authorization code flow with PKCE, in the browser, through a public client; (b) a backend for frontend (BFF), where the gateway runs the code flow as a confidential client and keeps the tokens in its session, behind a cookie; (c) the implicit flow or the password grant.
- Roles: (a) realm roles; (b) client roles of `qualitrace-api`.

## Decision Outcome

Chosen options: **the code flow with PKCE through a public client** and **realm roles**, because they match the master prompt and meet every driver.

The realm, defined in [`realm-qualitrace.json`](../../../infra/keycloak/realm-qualitrace.json):

- `qualitrace-web` is a public client. It allows the standard flow only, and it requires PKCE with S256: Keycloak refuses an authorization request without a code challenge. The implicit flow and direct access grants are off. Its redirect URIs and web origins are those of the Angular development server, `http://localhost:4200`.
- An audience mapper adds `qualitrace-api` to the `aud` claim of the access tokens of `qualitrace-web`.
- `qualitrace-api` is a confidential client with every flow disabled. It exists only as the audience of the API.
- The five roles of §3.6 are realm roles, so they arrive in the `realm_access.roles` claim.
- There is one fictitious demo user per role: `operator`, `inspector`, `manager`, `auditor` and `admin`, with addresses under the reserved `qualitrace.example` domain. Keycloak reads their shared password from the `DEMO_USERS_PASSWORD` variable when it imports the realm, so the file holds no secret.
- Access tokens last 5 minutes. Brute-force protection is on, and self-registration and password reset are off. HTTPS is required for every address outside the private ranges.

The local Keycloak runs with `KC_HOSTNAME=http://localhost:8180` and a dynamic backchannel: every token names the issuer `http://localhost:8180/realms/qualitrace`, and a service on the Docker network still reaches the key set and the token endpoint at `http://keycloak:8080`.

From phase 5, the gateway and every service validate access tokens as OAuth 2 resource servers: the signature against the realm's key set, the issuer, the expiry, and `qualitrace-api` in the audience. Realm roles become the authorities that each endpoint checks ([ADR-0008](0008-api-gateway-with-spring-cloud-gateway.md)).

### Consequences

- Good, because QualiTrace never sees a password: Keycloak runs the login, the brute-force protection and the sessions.
- Good, because a stolen authorization code is useless without its verifier, and the app needs no secret.
- Good, because the services authorize from the token alone, and they reject a token issued for another audience.
- Bad, because the access token lives in the browser, where a cross-site scripting flaw could steal it. Short-lived tokens, Angular's escaping of template output and the security headers of the gateway (phase 5) limit the risk; a BFF would remove it.
- Bad, because a realm change reaches an existing local database only after `task reset`: Keycloak skips the import of a realm that already exists.
- Neutral, because the demo users share one generated password. That is fine for a local realm of fictitious users, and wrong anywhere else.

### Confirmation

- Phase 1: a scripted sign-in checks that Keycloak refuses an authorization request without PKCE, that a demo user signs in with PKCE, that a wrong verifier is rejected, and that the access token carries the fixed issuer, the `qualitrace-api` audience and the user's role. The phase 1 report records it.
- Phase 5: every endpoint gets a test with an allowed role and one with a denied role (§3.6), and `docs/operations/security.md` holds the role matrix.

## Pros and Cons of the Options

### Code flow with PKCE through a public client

- Good, because OAuth 2.1 and the IETF guidance for browser-based apps recommend it over the implicit flow, and the master prompt names it.
- Good, because the app talks to Keycloak directly, through a standard OIDC client, with no session on the server.
- Bad, because the tokens are reachable from JavaScript in the browser.

### Backend for frontend at the gateway

- Good, because tokens never reach the browser, which holds only an HttpOnly session cookie.
- Bad, because the gateway becomes stateful, needs a shared session store to scale, and must defend against cross-site request forgery.
- Bad, because it departs from the public client that the master prompt specifies (§3.6).

### Implicit flow or password grant

- Bad, because OAuth 2.1 drops both: the implicit flow exposes tokens in URLs, and the password grant hands the user's password to the client.

### Realm roles

- Good, because they form one flat list, present in every access token by default.
- Bad, because every client of the realm sees them; with a single API, that costs nothing.

### Client roles of qualitrace-api

- Good, because they would scope the roles to the API, which helps when several APIs share a realm.
- Bad, because they need one more mapper and a nested claim, for no gain while there is one API.

## More Information

- Keycloak guides: [importing a realm](https://www.keycloak.org/server/importExport) and [hostname configuration](https://www.keycloak.org/server/hostname). [RFC 7636 (PKCE)](https://datatracker.ietf.org/doc/html/rfc7636) and [OAuth 2.0 for Browser-Based Applications](https://datatracker.ietf.org/doc/draft-ietf-oauth-browser-based-apps/).
- The OIDC client of the web app is chosen in phase 6, with an ADR if it is outside the stack of §4.
- Revisit the BFF option if the app ever keeps sensitive data in the browser, or if a security review asks for it.
