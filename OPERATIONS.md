# Portfolio deployment and operations

## Environments and variables

| Setting | Local | Staging / production |
| --- | --- | --- |
| Profile | `SPRING_PROFILES_ACTIVE=dev` | Staging: `staging`; production: `prod` |
| Listener | `PORT=8082` locally to match the Gateway upstream | Platform `PORT` |
| Database | Local PostgreSQL on port `5434`; see `.env.example` | Neon PostgreSQL over TLS; use pooled `-pooler` endpoint for runtime |
| `SPRING_DATASOURCE_USERNAME/PASSWORD` | Disposable local credentials | Managed secret; least-privilege runtime DML user |
| `AUTH_ISSUER`, `AUTH_JWKS_URI` | Local Central Auth configuration | Exact trusted HTTPS issuer/JWKS endpoint |
| `AUTH_ALLOWED_AUDIENCES` | `PORTFOLIO,portfolio-admin-web` | Exact token audiences issued for Portfolio |
| `APP_CORS_ALLOWED_ORIGINS` | Exact local frontend origins | Exact HTTPS frontend origins; wildcard patterns are rejected |
| `REDIS_URL` | Local Valkey | Shared Redis/Valkey URL for assertion replay protection |
| `SERVICE_ASSERTION_REQUIRED` | `false` unless local assertions are enabled | `true` (production/staging) |
| `GATEWAY_ASSERTION_PUBLIC_KEYS` | Unset | Trusted Gateway `kid=base64(X.509 public-key DER)` entries |
| `SERVICE_ASSERTION_MAXIMUM_LIFETIME`, `SERVICE_ASSERTION_CLOCK_SKEW`, `SERVICE_ASSERTION_MAXIMUM_BODY_BYTES` | `PT15S`, `PT2S`, `10485760` | Keep aligned with Gateway and verifier configuration |
| Pool settings | `DB_POOL_MAX_SIZE=10`, `DB_POOL_MIN_IDLE=2` | Tune to replica count and Neon connection quota |
| `SPRING_FLYWAY_ENABLED` | `true` for disposable local DB | `false` on web instances; reviewed one-off migration step only |

Never put production credentials, tokens or key material in `.env`, image layers, build arguments or Git. `.env.example` contains local-only placeholders. Use managed secrets. Portfolio remains a public-ingress Free Render Web Service; its `/api/**` endpoints require a valid one-time Gateway assertion in addition to the existing user JWT and authorization rules. This is application-level caller authentication, not private networking.

## Postman

Import `postman/portfolio-backend.postman_collection.json` and select one environment. Its requests use the Gateway contract; the local environment targets Gateway on port 8080, not the backend directly:

- `postman/environments/dev.postman_environment.json` targets Gateway at `http://localhost:8080` and Central Auth at `http://localhost:8081`; Portfolio Backend itself listens on `http://localhost:8082`.
- `postman/environments/prod.postman_environment.json` contains backend and Central Auth URL placeholders; replace them with the deployed HTTPS service URLs before use. If the backend is private, run Postman from an approved network that can reach it.

Set `email` and `password`, then run **Login (Portfolio administrator)** to capture an access token. Central Auth does not provide public Portfolio signup; the account must already have `PORTFOLIO_ADMIN`. Public GET endpoints can be called without a token. Admin API requests use the captured token, and the collection includes an unauthenticated admin denial check. The contact submission creates a test record; deleting a contact is permanent. Do not export or commit populated credentials or tokens.

## Migrations, recovery and probes

Review and back up before each schema change. Run Flyway as an approved deployment job using the release migration set and a direct Neon connection/migration role; use `SPRING_FLYWAY_ENABLED=true` only in that job. The runtime role should not own the schema or have DDL privileges. Run migrations before deploying app replicas with `SPRING_FLYWAY_ENABLED=false`; `ddl-auto=validate` will fail startup on schema drift. Use `sslmode=require` and budget Hikari maximum connections across every replica.

Probe `GET /actuator/health/readiness` and `/actuator/health/liveness`; health details are hidden. `/actuator/prometheus` requires `PORTFOLIO_ADMIN`; restrict scrapes to the monitoring network. Review request counts/status/latency, JVM and pool metrics, and alert on 401/403/5xx and database-pool saturation. Logs must not include authorization headers, JWTs, passwords, cookies, request bodies or query values.

Neon backup retention/PITR depends on the selected plan. Before production, confirm the plan and perform a restore into a new non-production database, then validate Flyway and public/admin reads without touching the source database. Record recovery-point and recovery-time results; this drill has not been performed here.

## Release checks and known risks

- [ ] Record pre-release user/business row counts and ID ranges; apply reviewed additive migrations; confirm local `Long` user IDs/business data are unchanged.
- [ ] Verify a mapped admin succeeds, a regular/unknown/disabled/unmapped subject fails closed, and direct `/api/**` requests without a valid one-time Gateway assertion are denied.
- [ ] Test Central Auth token signature, issuer, expiry, Portfolio audience and `PORTFOLIO_ADMIN` role independently of Gateway; test CORS allowed and rejected origins.
- [ ] Confirm Gateway routing, health, protected metrics, alerts, rollback compatibility and restore evidence.

Portfolio has no user email field; production account mapping needs owner-verified identity evidence and manual conflict resolution. Existing business data must not be recreated. Never re-enable old password authentication as a rollback shortcut. Keep prior app artifacts only if their auth behavior and schema compatibility have been explicitly assessed; they may have insecure role behavior.

## Gateway-only browser integration

Both Portfolio frontends call the Gateway origin and use the `/api/portfolio/**` route prefix. The Gateway strips `/api/portfolio` and forwards requests to the existing backend `/api/**` controller mappings. Local backend port is `8082`; local frontend origins are `http://localhost:5174` (public UI) and `http://localhost:5173` (Admin). Production CORS origins must be supplied through `APP_CORS_ALLOWED_ORIGINS`, not embedded in this profile.

Direct HTTP access to the backend remains possible because the Render service has a public hostname. To reject direct API calls, keep `SERVICE_ASSERTION_REQUIRED=true` and configure the Gateway public keys and shared Redis replay store. CORS does not provide caller authentication or network isolation.
