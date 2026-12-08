package org.denisborovkov.librarymanager2;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.bind.MethodArgumentNotValidException;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:librarymanager-tests;DB_CLOSE_DELAY=-1")
@Transactional
class LibraryManager2ApplicationTests {
    @Autowired private WebApplicationContext context;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").with(user("staff").roles("ADMIN")).with(csrf()))
                .apply(springSecurity()).build();
    }

    @Test
    void returnedUuidSupportsReadUpdateMetadataAndDelete() throws Exception {
        String body = mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Book","author":"Author","quantity":2,"pageCount":150}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String publicId = objectMapper.readTree(body).get("id").asString();
        mvc.perform(get("/api/books/{id}", publicId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(publicId));
        mvc.perform(patch("/api/books/{id}", publicId).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Updated","author":"Author"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Updated"));
        mvc.perform(patch("/api/metadata/metadata/{id}", publicId).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pageCount":250}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pageCount").value(250));
        mvc.perform(delete("/api/books/{id}", publicId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/books/{id}", publicId)).andExpect(status().isNotFound());
        entityManager.flush();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM book_metadata", Long.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM book_copies", Long.class)).isZero();
    }

    @Test
    void negativeQuantityReturnsBadRequest() throws Exception {
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Book","author":"Author","quantity":-1,"pageCount":100}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(result -> {
                    assertThat(result.getResolvedException()).isInstanceOf(MethodArgumentNotValidException.class);
                    var error = (MethodArgumentNotValidException) result.getResolvedException();
                    assertThat(error.getBindingResult().getFieldError("quantity")).isNotNull();
                });
    }

    @Test
    void missingQuantityReturnsBadRequest() throws Exception {
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Book","author":"Author","pageCount":100}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(result -> {
                    assertThat(result.getResolvedException()).isInstanceOf(MethodArgumentNotValidException.class);
                    var error = (MethodArgumentNotValidException) result.getResolvedException();
                    assertThat(error.getBindingResult().getFieldError("quantity")).isNotNull();
                });
    }
}
