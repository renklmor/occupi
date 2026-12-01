# Test Documentation for Class `DatabaseManager.java`

## 1. Introduction

`DatabaseManager` wraps a `DataSource` to provide schema initialisation and a simple connection accessor.
It is tested with an in-memory H2 database configured in PostgreSQL-compatibility mode.

## 2. Test Strategy

- **Test Type:** Unit / Integration-lite Tests using JUnit Jupiter and H2 in-memory DB
- **Mock Dependencies:** none — uses a real `JdbcDataSource` (H2)
- **Test Goals:** Verify schema creation, empty-DB detection, connection availability, and idempotent initialisation.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `initializeSchema()` | Creates all required database tables; must be idempotent |
| `isDatabaseEmpty()` | Returns `true` when no data rows exist |
| `getConnection()` | Returns an open `java.sql.Connection` |

### 3.2 Equivalence Classes & Test Cases

#### `initializeSchema()`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| First invocation on empty DB | Fresh H2 instance | No exception thrown |
| Second invocation | Called twice | No exception thrown (idempotent) |

#### `isDatabaseEmpty()`

| Equivalence Class | Setup | Expected Outcome |
|---|---|---|
| After schema init, no data | `initializeSchema()` called, no rows inserted | Returns `true` |

#### `getConnection()`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| DataSource available | H2 DataSource configured | Returns non-null, open `Connection` |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `~80%`
- Line Coverage: `~90%`

## 5. Conclusion

Schema initialisation, idempotency, and connection retrieval are verified with an H2 in-memory database.
