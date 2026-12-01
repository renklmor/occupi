# Backup And Restore

## Backup
1. Run `pg_dump` with a privileged operational account.
2. Store dump in encrypted storage.
3. Verify backup checksum and retention tags.

## Restore
1. Restore into a staging database first.
2. Validate schema versions and row counts.
3. Approve and restore to target environment.


