# Test Documentation for Class `UserSeeder.java`

## 1. Introduction

`UserSeeder` is a Spring `ApplicationRunner` that seeds the three built-in accounts (`guest`, `user`, `admin`)
on application startup. If an account already exists with an unchanged password it is left untouched; if the
configured password has changed the hash is updated.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `UserRepository`
- **Test Goals:** Verify correct account creation, role assignment, BCrypt hashing, and update-on-password-change logic.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `run(ApplicationArguments)` | Seeds / updates the three fixed accounts on startup |

### 3.2 Equivalence Classes & Test Cases

#### `run(ApplicationArguments)`

| Equivalence Class | Setup | Expected Outcome |
|---|---|---|
| All users new | `findByUsername` returns empty for all three | `save` called 3 times; usernames: `guest`, `user`, `admin` |
| Passwords BCrypt-hashed | All users new | All saved password hashes start with `$2a$` |
| Correct roles assigned | All users new | `guest` → `GUEST`, `user` → `USER`, `admin` → `SUPER_ADMIN` |
| Existing user, password unchanged | `user` account exists with current password hash | `user` account NOT saved again |
| Existing user, password changed | `admin` account exists with old hash | `admin` re-saved with new BCrypt hash matching current config |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

Seeding logic is fully tested including the idempotency guard and password-rotation behavior.
