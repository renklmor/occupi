# Test Documentation for Class `FeedbackController.java`

## 1. Introduction

`FeedbackController` exposes a single `POST /api/feedback` endpoint. It forwards the subject and body from
the request to `EmailService`. On success it returns `200 OK`; if the email service throws, it returns `500`.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `EmailService`
- **Test Goals:** Verify HTTP status codes and correct delegation to `EmailService`.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `submitFeedback(FeedbackRequest)` | Sends feedback via email; returns result |

### 3.2 Equivalence Classes & Test Cases

#### `submitFeedback(FeedbackRequest)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Email sent successfully | Valid subject and body | `200 OK`; response body contains `"message": "Feedback sent"` |
| Email service throws | `EmailService.sendFeedback` throws `RuntimeException` | `500 Internal Server Error`; response body contains `"error"` key |
| Correct values forwarded | Subject `"Hello"`, body `"World"` | `EmailService.sendFeedback("Hello", "World")` called exactly once |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

All feedback submission paths are covered, including the error-handling fallback.
