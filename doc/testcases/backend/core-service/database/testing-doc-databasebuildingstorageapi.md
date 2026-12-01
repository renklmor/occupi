# Test Documentation for Class `DatabaseBuildingStorageAPI.java`

## 1. Introduction

`DatabaseBuildingStorageAPI` implements `BuildingStorageAPI` using JPA. It maps `BuildingEntity` rows to
`Building` domain objects via `JpaDomainMapper`, and saves buildings by deleting all existing records before
inserting the new set.

## 2. Test Strategy

- **Test Type:** Unit Tests using JUnit Jupiter and Mockito
- **Mock Dependencies:** `BuildingRepository`
- **Test Goals:** Verify domain-object mapping, correct save sequence (delete→flush→saveAll), and empty-repository handling.

## 3. Test Scope

### 3.1 Methods to Test

| Method | Description |
|---|---|
| `getBuildings()` | Loads all buildings from the repository and maps them to `Building` domain objects |
| `saveBuildings(List<Building>)` | Replaces all persisted buildings with the provided list |

### 3.2 Equivalence Classes & Test Cases

#### `getBuildings()`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| Repository contains 1 building | Entity with `shortName="ZL"`, 1 room `"ZL_06.01"` | Returns 1 `Building` with correct `BuildingInfo.shortName` and 1 room with correct name |
| Empty repository | Repository returns `[]` | Returns empty list |

#### `saveBuildings(List<Building>)`

| Equivalence Class | Input | Expected Outcome |
|---|---|---|
| List with 1 building | Valid `Building` object | `deleteAll()` then `flush()` then `saveAll(...)` called in order |

## 4. Test Coverage

Test coverage was last updated on 11.05.2026.

- Method Coverage: `100%`
- Branch Coverage: `100%`
- Line Coverage: `100%`

## 5. Conclusion

Mapping fidelity, deletion-before-save, and empty-list edge case are all covered.
