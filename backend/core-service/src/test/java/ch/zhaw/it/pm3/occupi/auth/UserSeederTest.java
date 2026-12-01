package ch.zhaw.it.pm3.occupi.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserSeederTest {

    @Mock private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private UserSeeder seeder;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        seeder = new UserSeeder(userRepository, passwordEncoder);
        ReflectionTestUtils.setField(seeder, "guestPassword", "guestPass");
        ReflectionTestUtils.setField(seeder, "userPassword",  "userPass");
        ReflectionTestUtils.setField(seeder, "adminPassword", "adminPass");
    }

    @Test
    void run_allUsersNew_createsThreeAccounts() throws Exception {
        when(userRepository.findByUsername(any())).thenReturn(Optional.empty());

        seeder.run(null);

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository, times(3)).save(captor.capture());
        List<UserEntity> saved = captor.getAllValues();
        assertThat(saved).extracting(UserEntity::getUsername)
                .containsExactlyInAnyOrder("guest", "user", "admin");
    }

    @Test
    void run_newUsers_hashesPasswordsWithBcrypt() throws Exception {
        when(userRepository.findByUsername(any())).thenReturn(Optional.empty());

        seeder.run(null);

        var captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository, times(3)).save(captor.capture());
        captor.getAllValues().forEach(u ->
                assertThat(u.getPasswordHash()).startsWith("$2a$") // BCrypt prefix
        );
    }

    @Test
    void run_newUsers_assignsCorrectRoles() throws Exception {
        when(userRepository.findByUsername(any())).thenReturn(Optional.empty());

        seeder.run(null);

        verify(userRepository).save(argThat(u -> u.getUsername().equals("guest") && u.getRole() == UserRole.GUEST));
        verify(userRepository).save(argThat(u -> u.getUsername().equals("user")  && u.getRole() == UserRole.USER));
        verify(userRepository).save(argThat(u -> u.getUsername().equals("admin") && u.getRole() == UserRole.SUPER_ADMIN));
    }

    @Test
    void run_existingUserWithUnchangedPassword_doesNotUpdate() throws Exception {
        String currentHash = passwordEncoder.encode("userPass");
        UserEntity existing = new UserEntity("user", currentHash, UserRole.USER);
        when(userRepository.findByUsername("user")).thenReturn(Optional.of(existing));
        when(userRepository.findByUsername("guest")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("admin")).thenReturn(Optional.empty());

        seeder.run(null);

        // "user" account should NOT be saved again — password unchanged
        verify(userRepository, never()).save(argThat(u -> u.getUsername().equals("user") && u == existing));
    }

    @Test
    void run_existingUserWithChangedPassword_updatesHash() throws Exception {
        String oldHash = passwordEncoder.encode("oldPassword");
        UserEntity existing = new UserEntity("admin", oldHash, UserRole.ADMIN);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(existing));
        when(userRepository.findByUsername("guest")).thenReturn(Optional.empty());
        when(userRepository.findByUsername("user")).thenReturn(Optional.empty());

        seeder.run(null); // adminPassword is now "adminPass"

        verify(userRepository).save(argThat(u ->
                u.getUsername().equals("admin") &&
                u.getRole() == UserRole.SUPER_ADMIN &&
                passwordEncoder.matches("adminPass", u.getPasswordHash())
        ));
    }
}
