# Central Auth migration

## Audited Portfolio state

- `users.id` is a generated `Long` primary key. It remains unchanged.
- `users` contains `username`, `password`, and a string `role`; there is no Portfolio email column.
- The bootstrap initializer encoded `admin123` with Spring BCrypt, assigned `ADMIN`, and printed the credentials. The authentication loader nevertheless granted `ROLE_ADMIN` to every username. Both the initializer and local login/token code have been removed. Treat any credentials created by that initializer as compromised; do not reuse them in Central Auth.
- The repository does not prove the hash format of deployed user rows. Do not copy local hashes or plaintext passwords. Provision/re-enroll Central Auth accounts through its approved secure process.
- The inspected business entities have no foreign-key or object relationship to `User`; project/profile/skill/contact primary keys and data are independent of this identity mapping.
- No controller reads an authentication principal. Previously, the local username was the principal used only by the JWT filter.
- Public routes are `GET /api/public/profile`, `GET /api/public/projects[/**]`, `GET /api/public/skills`, `GET /api/public/site-settings`, and `POST /api/public/contacts`. Administrative operations are under `/api/admin/**`. Other application routes now require authentication by default.

## Central token contract

Configure `AUTH_ISSUER`, `AUTH_JWKS_URI`, and `AUTH_ALLOWED_AUDIENCES` in each environment. Defaults match the Central Auth service's documented issuer/JWKS endpoint and Portfolio token audiences (`PORTFOLIO` for direct tokens and `portfolio-admin-web` for the admin SSO exchange). Tokens must have a single configured audience, `application=PORTFOLIO`, UUID `sub`, and an array-valued `roles` claim. The decoder independently enforces RS256, signature, issuer, and timestamp validation. Only the exact central role `PORTFOLIO_ADMIN` grants access to `/api/admin/**`; the legacy `users.role` value is not used for authorization.

## Staged cutover and account linking

1. Take a database backup and record the pre-migration counts/IDs of `users`, `projects`, `profile`, `skill`, `skill_category`, and `contacts`. Apply `V1__add_central_auth_user_mapping.sql` to the existing populated schema. Flyway baselines an existing schema at version 0; keep `ddl-auto=validate` and verify startup does not alter business tables.
2. Inventory local user rows through a protected operational process. Because the Portfolio user model has no email field, verify each account's email with its owner using the approved account-recovery process. Never derive an email from `username`. Use Central Auth's administrative process to verify the exact normalized email and obtain the corresponding UUID subject. Do not export passwords/tokens or place them in migration files.
3. Resolve duplicate local accounts, duplicate central identities, unverified email, and any other ambiguity manually. Do not auto-merge. Store only a reviewed `local users.id` → Central Auth UUID mapping in the secured migration operation; the unique index rejects one central identity linked to multiple local accounts while allowing multiple unmapped (`NULL`) subjects.
4. Apply each approved mapping inside a transaction using a conditional update that returns the local ID; require one returned row and roll back the batch if any update changes zero or multiple rows:

   ```sql
   BEGIN;
   UPDATE users
   SET central_subject = '00000000-0000-4000-8000-000000000001'::uuid
   WHERE id = 123 AND central_subject IS NULL
   RETURNING id;
   -- Commit only after verifying exactly one returned ID and reviewing the batch.
   COMMIT;
   ```

   Keep unmapped accounts blocked from authenticated routes until resolved. Set `users.enabled = FALSE` for Portfolio accounts that are disabled; re-enable only through an approved process.
5. Deploy the central-token-only backend after the subject mapping is reviewed. Confirm user IDs and business data are unchanged, then test central login/SSO tokens, admin and non-admin requests, disabled/unmapped subjects, and direct backend access. Do not run the old local-login backend alongside this release; it can grant admin authority independently.

## Validation queries

Run after mapping and retain aggregate counts without exporting credentials:

```sql
SELECT
    COUNT(*) FILTER (WHERE central_subject IS NOT NULL) AS mapped,
    COUNT(*) FILTER (WHERE central_subject IS NULL) AS unmapped,
    COUNT(*) FILTER (WHERE enabled = FALSE) AS disabled
FROM users;

SELECT central_subject, COUNT(*)
FROM users
WHERE central_subject IS NOT NULL
GROUP BY central_subject
HAVING COUNT(*) > 1;

SELECT COUNT(*) AS users, MIN(id) AS min_user_id, MAX(id) AS max_user_id FROM users;
SELECT COUNT(*) AS projects, MIN(id) AS min_project_id, MAX(id) AS max_project_id FROM projects;
SELECT COUNT(*) AS profiles, MIN(id) AS min_profile_id, MAX(id) AS max_profile_id FROM profile;
SELECT COUNT(*) AS skills, MIN(id) AS min_skill_id, MAX(id) AS max_skill_id FROM skill;
SELECT COUNT(*) AS skill_categories, MIN(id) AS min_category_id, MAX(id) AS max_category_id FROM skill_category;
SELECT COUNT(*) AS contacts, MIN(id) AS min_contact_id, MAX(id) AS max_contact_id FROM contact;
```

Compare business-table counts and ID ranges with the pre-migration record. Resolve duplicate-email conflicts from the verified-email mapping worksheet before applying mappings; the `users` table intentionally stores neither email nor unverified email candidates.

The deployment report must include `mapped`, `unmapped`, `disabled`, and `conflicting` account counts. `conflicting` is the number of local account rows whose verified-email/identity review is unresolved (including duplicate or ambiguous email candidates) in the secured mapping worksheet; it cannot be calculated from Portfolio SQL because no email is stored. Do not include worksheet email values in the report.

## Rollback

The migration is additive and does not update user IDs or business rows. If cutover validation fails, stop the rollout and route traffic to a reviewed central-token-compatible release; do not restore the removed local-password login or its insecure role behavior. Retain the new columns and mapping data while investigating. Only remove this migration's additions after a separately reviewed rollback confirms no release depends on them, no required account mapping would be lost, and a fresh backup is available. Password and role columns are retained for a controlled rollback review and must not be used to grant access.
