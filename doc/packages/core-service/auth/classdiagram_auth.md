```mermaid
classDiagram
direction BT

class AuthController {
    - JwtUtil jwtUtil
    - UserRepository userRepository
    - PasswordEncoder passwordEncoder
    - EmailService emailService
    + login(LoginRequest) ResponseEntity~?~
    + register(RegisterRequest) ResponseEntity~?~
    + verifyEmail(String) ResponseEntity~?~
    + guestLogin() ResponseEntity~?~
}

class JwtUtil {
    - String secret
    - long expirationMs
    + generateToken(String, UserRole) String
    + extractClaims(String) Claims
    + isValid(String) boolean
    - key() SecretKey
}

class JwtAuthFilter {
    - JwtUtil jwtUtil
    - UserRepository userRepository
    + doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain) void
}

class UserEntity {
    <<Entity>>
    - Integer id
    - String username
    - String passwordHash
    - UserRole role
    - boolean emailVerified
    - String verificationToken
    - boolean enabled
    + getId() Integer
    + getUsername() String
    + getPasswordHash() String
    + getRole() UserRole
    + isEnabled() boolean
    + isEmailVerified() boolean
}

class UserRole {
    <<enumeration>>
    + GUEST
    + USER
    + ADMIN
    + SUPER_ADMIN
    + hasAdminPrivileges() boolean
    + isSuperAdmin() boolean
    + isAssignable() boolean
}

class UserRepository {
    <<Interface>>
    + findByUsername(String) Optional~UserEntity~
}

class UserSeeder {
    - UserRepository userRepository
    - PasswordEncoder passwordEncoder
    + run(ApplicationArguments) void
}

class UserAdministrationController {
    - UserAdministrationService userAdministrationService
    + listUsers(Authentication) ResponseEntity~List~
    + removeAdmin(Integer, Authentication) ResponseEntity~Void~
    + changeUserRole(Integer, ChangeUserRoleRequest, Authentication) ResponseEntity~Void~
    + setUserEnabled(Integer, Authentication) ResponseEntity~Void~
}

class UserAdministrationService {
    - UserRepository userRepository
    + listUsers(String) List~UserSummaryResponse~
    + removeAdmin(String, Integer) void
    + changeUserRole(String, Integer, UserRole) void
}

AuthController --> JwtUtil
AuthController --> UserRepository
AuthController --> EmailService
JwtAuthFilter --> JwtUtil
JwtAuthFilter --> UserRepository
UserEntity --> UserRole
UserSeeder --> UserRepository
UserAdministrationController --> UserAdministrationService
UserAdministrationService --> UserRepository
```
