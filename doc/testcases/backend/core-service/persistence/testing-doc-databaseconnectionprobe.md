# Test Documentation for Class `DatabaseConnectionProbe.java`

## 1. Introduction

`DatabaseConnectionProbe` inspects the Spring `DataSource` availability and reports a status map used by
`ReadinessService`. When no `DataSource` is available (simulation/mock profile) it returns `"NOT_APPLICABLE"`.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `Environment`, `ObjectProvider<DataSource>`
- **Test Goals:** Verify correct status output when no data source is present.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `status()` | Returns a map with database connection status, mode, URL, driver, and flags |

### 3.2 Equivalence Classes & Test Cases

#### `status()`

| Equivalence Class | Setup | Expected Outcome |
|---|---|---|
| No `DataSource` (mock mode) | `dataSourceProvider.getIfAvailable()` returns `null`; `app.database.mode=mock` | `status="NOT_APPLICABLE"`, `mode="mock"`, `applicable=false`, `connected=true`, `driver="none"` |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `~50%`
- Branch Coverage: `~50%`
- Line Coverage: `~50%`

## 5. Conclusion

The no-DataSource path is tested. Coverage for the live-DB path requires an integration test with a real DataSource.
