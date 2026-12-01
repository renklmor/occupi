package ch.zhaw.it.pm3.occupi.auth;

import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

/**
 * JPA entity representing an application user stored in the {@code users} table.
 * Passwords are persisted as BCrypt hashes; plaintext is never stored.
 * <p>
 * The {@code enabled} flag disables login and authenticated requests while
 * retaining the user row for traceability.
 */
@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = true;

    @Column(name = "verification_token")
    private String verificationToken;

    @Column(nullable = false)
    private boolean enabled = true;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "user_permissions", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission", nullable = false)
    private Set<UserPermission> permissions = new HashSet<>();

    protected UserEntity() {}

    /**
     * @param username     the unique login name (email for regular users)
     * @param passwordHash BCrypt hash of the user's password
     * @param role         the user's role
     */
    public UserEntity(String username, String passwordHash, UserRole role) {
        this.username     = username;
        this.passwordHash = passwordHash;
        this.role         = role;
    }

    public Integer getId()                  { return id; }
    public String  getUsername()            { return username; }
    public String  getPasswordHash()        { return passwordHash; }
    public UserRole getRole()               { return role; }
    public boolean isEmailVerified()        { return emailVerified; }
    public String  getVerificationToken()   { return verificationToken; }
    /**
     * @return explicit permission denials applied to this user
     */
    public Set<UserPermission> getPermissions() { return permissions; }

    /**
     * @return {@code true} when the account can authenticate
     */
    public boolean isEnabled()              { return enabled; }

    public void setPasswordHash(String passwordHash)       { this.passwordHash = passwordHash; }
    public void setRole(UserRole role)                     { this.role = role; }
    public void setEmailVerified(boolean emailVerified)    { this.emailVerified = emailVerified; }
    public void setVerificationToken(String token)         { this.verificationToken = token; }

    /**
     * Adds an explicit permission denial.
     *
     * @param permission denial to add
     */
    public void addPermission(UserPermission permission)    { this.permissions.add(permission); }

    /**
     * Removes an explicit permission denial.
     *
     * @param permission denial to remove
     */
    public void removePermission(UserPermission permission) { this.permissions.remove(permission); }

    /**
     * Sets whether the account can authenticate. Disabled users are retained in
     * the database instead of being deleted.
     *
     * @param enabled requested access state
     */
    public void setEnabled(boolean enabled)                { this.enabled = enabled; }
}
