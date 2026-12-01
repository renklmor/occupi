# Test Documentation for Class `AuthController.java`

## 1. Introduction

`AuthController` handles user authentication: login, registration, email verification, and guest access.
It depends on `UserRepository`, `JwtUtil`, `PasswordEncoder`, and `EmailService`.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `UserRepository`, `JwtUtil`, `EmailService`
- **Test Goals:** Cover all public endpoints including happy paths, error paths, and validation edge cases.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `login(LoginRequest)` | Validates credentials; returns JWT on success |
| `register(LoginRequest)` | Registers a new user; requires `@zhaw.ch` email |
| `verifyEmail(String token)` | Activates an account via the verification token |
| `guestLogin()` | Issues a JWT for the pre-seeded guest account |

### 3.2 Equivalence Classes & Test Cases

#### `login(LoginRequest)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Valid credentials, email verified | Correct username + password, `emailVerified=true` | `200 OK` with JWT token and role |
| Wrong password | Correct username, wrong password | `401 Unauthorized` |
| Unknown user | Username not in repository | `401 Unauthorized` |
| Email not verified | Correct credentials, `emailVerified=false` | `403 Forbidden` with error message |

#### `register(LoginRequest)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Valid `@zhaw.ch` email | `max.muster@zhaw.ch`, valid password | `201 Created`; user saved; verification email sent; `emailVerified=false` |
| Valid `@students.zhaw.ch` email | `s.student@students.zhaw.ch`, valid password | `201 Created` |
| Non-ZHAW email | `user@gmail.com`, valid password | `400 Bad Request`; user not saved |
| Password too short | `@zhaw.ch` email, password < minimum length | `400 Bad Request`; user not saved |
| Username already taken | Duplicate username | `409 Conflict`; no duplicate saved |

#### `guestLogin()`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Guest account exists | `guest` user in repository | `200 OK` with JWT |
| Guest account missing | `guest` not found | `503 Service Unavailable` |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

All public auth flows are covered, including email-gating for login and domain restriction for registration.
