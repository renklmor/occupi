# Test Documentation for Class `JwtAuthFilter.java`

## 1. Introduction

`JwtAuthFilter` is a Spring Security `OncePerRequestFilter` that extracts a JWT from the `Authorization` header,
validates it, and sets the Spring `SecurityContext` authentication when valid.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `HttpServletRequest`, `HttpServletResponse`, `FilterChain`
- **Test Goals:** Verify that valid tokens authenticate the request and that invalid or missing tokens pass through without authentication.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain)` | Core filter logic: extracts, validates JWT; sets or skips authentication |

### 3.2 Equivalence Classes & Test Cases

#### `doFilterInternal(...)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Valid `Bearer` token | `Authorization: Bearer <valid-jwt>` | `SecurityContext` authentication set; filter chain continues |
| Valid token — correct role | Token with `UserRole.ADMIN` | Authentication authority contains `ROLE_ADMIN` |
| Missing header | `Authorization` header absent | No authentication set; filter chain continues |
| Non-Bearer scheme | `Authorization: Basic dXNlcjpwYXNz` | No authentication set; filter chain continues |
| Invalid token | `Authorization: Bearer not.a.valid.token` | No authentication set; filter chain continues |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

All token-bearing and token-absent request patterns are covered, including role propagation into the security context.
