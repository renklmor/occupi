package ch.zhaw.it.pm3.occupi.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link UserEntity} instances.
 */
public interface UserRepository extends JpaRepository<UserEntity, Integer> {

    /**
     * Looks up a user by their unique login name.
     *
     * @param username the username to search for
     * @return the matching user, or empty if not found
     */
    Optional<UserEntity> findByUsername(String username);

    /**
     * Looks up a user by the email verification token issued at registration.
     *
     * @param verificationToken token sent in the verification email
     * @return the matching user, or empty if not found
     */
    Optional<UserEntity> findByVerificationToken(String verificationToken);

    /**
     * Counts users with a specific role and access state.
     * <p>
     * Active super admin protection uses this method so disabled super admins do
     * not satisfy the "at least one super admin remains" invariant.
     *
     * @param role role to count
     * @param enabled requested access state
     * @return number of users matching both fields
     */
    long countByRoleAndEnabled(UserRole role, boolean enabled);
}
