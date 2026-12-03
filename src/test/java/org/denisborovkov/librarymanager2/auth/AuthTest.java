package org.denisborovkov.librarymanager2.auth;

import org.denisborovkov.librarymanager2.model.CustomUserDetails;
import org.denisborovkov.librarymanager2.model.User;
import org.denisborovkov.librarymanager2.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:auth-tests")
@Transactional
public class AuthTest {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;
    private User reader;

    @BeforeEach
    void saveTestUser() {
        User user = new User();
        user.setUsername("test");
        user.setPassword(
                passwordEncoder.encode(
                        "password")
        );
        reader = userRepository.save(user);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void shouldAuthenticateExistingUser() {

        Authentication token =
                UsernamePasswordAuthenticationToken
                        .unauthenticated(
                                "test",
                                "password");

        Authentication result = authenticationManager.authenticate(token);

        assertTrue(result.isAuthenticated());
        CustomUserDetails principal = assertInstanceOf(CustomUserDetails.class, result.getPrincipal());
        assertNotNull(principal.getId());
        assertEquals("test", result.getName());
    }

    @Test
    void invalidLoginReturnsLocalizedProblem() throws Exception {
        mvc.perform(post("/api/v1/auth/login").with(csrf()).locale(Locale.of("ru"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"test","password":"wrong"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Ошибка аутентификации"));
    }

    @Test
    void readerCanUpdateOwnCredentialsAndKeepActiveStatus() throws Exception {
        var session = login("password");
        mvc.perform(patch("/api/v1/users/update").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(profile(reader.getId(), "")))
                .andExpect(status().isOk());
        login("updated");
    }

    @Test
    void readerCannotUpdateAnotherAccountOrSetAccountStatus() throws Exception {
        User other = new User();
        other.setUsername("other");
        other.setPassword(passwordEncoder.encode("original"));
        userRepository.save(other);
        var session = login("password");

        mvc.perform(patch("/api/v1/users/update").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(profile(other.getId(), "")))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/users/update").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profile(reader.getId(), ",\"userStatus\":\"INACTIVE\"")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/users/delete").session(session).with(csrf())
                        .param("id", other.getId().toString()))
                .andExpect(status().isForbidden());
        assertTrue(passwordEncoder.matches("original", other.getPassword()));
        assertTrue(other.isEnabled());
        assertTrue(reader.isEnabled());
    }

    private MockHttpSession login(String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/v1/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"test","password":"%s"}
                                """.formatted(password)))
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }

    private String profile(Long id, String statusField) {
        return """
                {"id":%d,"username":"test","password":"updated","firstName":"Updated","lastName":"Reader"%s}
                """.formatted(id, statusField);
    }
}
