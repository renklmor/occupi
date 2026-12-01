# Test Documentation for Class `HealthController.java`

## 1. Introduction

`HealthController` exposes two endpoints:
- `GET /api/health` — simple liveness probe returning `{"status": "UP"}`.
- `GET /api/system/status` — full readiness report delegated to `ReadinessService`.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `ReadinessService`
- **Test Goals:** Verify correct HTTP status codes for UP/DOWN readiness states and static liveness response.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `health()` | Returns a static `{"status":"UP"}` map |
| `readiness()` | Delegates to `ReadinessService`; returns `200` or `503` based on report status |

### 3.2 Equivalence Classes & Test Cases

#### `health()`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Always UP | No input | Returns `Map{"status": "UP"}` |

#### `readiness()`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Report status UP | `ReadinessService` returns report with `"status"="UP"` | `200 OK` with the full report as body |
| Report status DOWN | `ReadinessService` returns report with `"status"="DOWN"` | `503 Service Unavailable` with the full report as body |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

The health controller is fully tested; the liveness endpoint is trivial and the readiness endpoint correctly maps UP/DOWN to HTTP status codes.
