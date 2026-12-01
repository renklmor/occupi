# Database Governance (Server-Centric, Public-Safe)

This `db/` folder is intentionally designed for a repository that may be public.

## Why This Folder Exists

- Production database implementation is managed on server-side private storage.
- This repository keeps governance rules, safe metadata, and operational documentation.
- We avoid exposing internal table DDL, grants, and environment-specific SQL in Git.

In short:
- Server = execution source of truth.
- Repo = governance and public-safe reference.

## Security And Exposure Decisions

### 1) Hide internal DB structure from public Git

Detailed scripts (`CREATE TABLE`, `ALTER TABLE`, `GRANT`, seed data) are intentionally not committed here.

Reason:
- Reduces architecture exposure.
- Reduces attack surface and reconnaissance value.
- Keeps sensitive operational detail in private/server controls.

### 2) Use placeholders in committed config templates

Files like `db/env/db-access.example.env` contain placeholders such as `<set-on-server>`.

Reason:
- No accidental secret leakage.
- No accidental publication of internal hostnames/ports/db names.
- Clear boundary between documentation and runtime configuration.

### 3) Keep role model and boundaries visible at policy level

Public policy still documents logical boundaries:
- `sensor.*` for ingestion/telemetry
- `core.*` for business/domain data
- `public_api.*` for external read-only interface

Runtime role intent:
- `sensor_writer`
- `core_writer`
- `external_reader` (read-only)

Hard rule:
- Never expose broad DB credentials to external systems.

## Folder Responsibilities

```text
db/
  README.md                        # This decision and policy document
  contracts/
    server-live-manifest.md        # Server-side source-of-truth contract (placeholder path)
    schemas/                       # High-level schema-contract placeholders only
  governance/
    runbooks/                      # Operational procedures (backup, incidents)
  reference/
    applied_versions_prod.txt      # Public-safe deployment metadata only
    migrations/PUBLIC_NOTE.md      # Notice that SQL lives privately
    roles/PUBLIC_NOTE.md           # Notice that SQL lives privately
    seeds/PUBLIC_NOTE.md           # Notice that SQL lives privately
  env/
    db-access.example.env          # Placeholder template, never runtime secrets
```

## Public vs Private Boundary

Public-safe in this repo:
- Governance docs and runbooks
- Placeholder templates
- High-level ownership model
- Migration metadata (`version/status/time`)

Private/server-only:
- Full migration SQL scripts
- Full grant/role SQL scripts
- Seed SQL with real data assumptions
- Environment-specific scripts and secrets

## Update Workflow After Deployment

After every production DB deployment:

1. Apply scripts on server-side private path (see `db/contracts/server-live-manifest.md`).
2. Record checksums and deployment evidence in private ops tooling.
3. Update `db/reference/applied_versions_prod.txt` with public-safe metadata.
4. If emergency hotfix happened on server, mirror only safe metadata back in next PR.

Recommended private migration naming (server-side):
- `VYYYYMMDDHHMM__short_description.sql`

## Guardrails (Do / Don't)

Do:
- Keep secrets and internal infra details off Git.
- Use role separation (`sensor_writer`, `core_writer`, `external_reader`).
- Keep repo metadata synchronized with production state.

Don't:
- Commit `CREATE TABLE`, `ALTER TABLE`, `GRANT`, or environment-specific SQL into `db/reference/*`.
- Commit passwords, tokens, or real connection endpoints.
- Treat repo templates as executable production config.

## Common Pitfalls

- Drift: server changed, repo metadata not updated.
- Over-sharing: adding “temporary” SQL to Git during incidents.
- Misuse: treating `db/env/*.example.*` as runtime configuration.

If unsure whether a file is safe for public Git, assume it is not and keep it server-side.

