# Server-Live Database Manifest

This file defines where production-authoritative DB scripts live on servers.

## Canonical Server Path
- `<server-managed-db-live-path>`

## Expected Server Layout
```text
<server-managed-db-live-path>/
  migrations/
  roles/
  runbooks/
  checksums/
```

## Governance Rules
- Production changes are executed from server-managed scripts only.
- Repository `db/reference/*` is a synchronized reference copy, not the execution source.
- Every production rollout must publish checksums for executed scripts.
- Any server-side hotfix must be mirrored back to repository reference files in the next PR.

