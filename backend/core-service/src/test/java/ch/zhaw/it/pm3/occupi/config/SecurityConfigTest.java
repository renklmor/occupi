package ch.zhaw.it.pm3.occupi.config;

import ch.zhaw.it.pm3.occupi.auth.JwtAuthFilter;
import ch.zhaw.it.pm3.occupi.auth.JwtUtil;
import ch.zhaw.it.pm3.occupi.auth.UserRepository;
import ch.zhaw.it.pm3.occupi.favorite.FavoriteController;
import ch.zhaw.it.pm3.occupi.favorite.UserFavoriteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FavoriteController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class})
class SecurityConfigTest {

    @Autowired private MockMvc mvc;

    @MockitoBean private JwtUtil jwtUtil;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private UserFavoriteRepository favoriteRepository;

    @Test
    void guest_canRead() throws Exception {
        mvc.perform(get("/api/favorites").with(user("guest").roles("GUEST")))
                .andExpect(status().isUnauthorized()); // passes security; controller finds no such user
    }

    @Test
    void guest_cannotWrite() throws Exception {
        mvc.perform(post("/api/favorites/ZL O5.01").with(user("guest").roles("GUEST")))
                .andExpect(status().isForbidden());
    }

    @Test
    void user_canWrite() throws Exception {
        mvc.perform(post("/api/favorites/ZL O5.01").with(user("alice").roles("USER")))
                .andExpect(status().isUnauthorized()); // passes security; controller finds no such user
    }

    @Test
    void anonymous_cannotRead() throws Exception {
        mvc.perform(get("/api/favorites")).andExpect(status().isForbidden());
    }
}
