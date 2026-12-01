# Test Documentation for Class `JwtUtil.java`

## 1. Introduction

`JwtUtil` generates and validates JSON Web Tokens (JWT). It uses an HMAC-SHA256 secret and configurable expiry.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter
- **Test Goals:** Verify token generation, claims extraction, and validation logic including expiry and tampering.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `generateToken(String username, UserRole role)` | Creates a signed JWT with subject and role claim |
| `isValid(String token)` | Returns `true` if the token is well-formed, signed, and not expired |
| `extractClaims(String token)` | Parses and returns the token claims; throws on invalid input |

### 3.2 Equivalence Classes & Test Cases

#### `generateToken(String username, UserRole role)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Valid user and role | `"alice"`, `UserRole.USER` | Token contains correct subject claim |
| Role encoded | `"alice"`, `UserRole.ADMIN` | Token contains `"role"` claim equal to `"ADMIN"` |
| Guest role | `"guest"`, `UserRole.GUEST` | Token contains `"role"` claim equal to `"GUEST"` |

#### `isValid(String token)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Fresh valid token | Token just generated | `true` |
| Tampered token | Last 4 chars replaced | `false` |
| Expired token | `expirationMs` set to `-1000` | `false` |
| Random string | `"not.a.jwt"` | `false` |

#### `extractClaims(String token)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Valid token | Well-formed JWT | Returns `Claims` object |
| Garbage input | `"garbage"` | Throws `Exception` |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

All token lifecycle scenarios are tested: creation, validation, expiry, and tampering detection.
