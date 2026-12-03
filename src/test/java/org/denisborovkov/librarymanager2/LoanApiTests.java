package org.denisborovkov.librarymanager2;

import org.denisborovkov.librarymanager2.enums.UserStatus;
import org.denisborovkov.librarymanager2.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:loan-api-tests;DB_CLOSE_DELAY=-1")
class LoanApiTests {
    @Autowired private WebApplicationContext context;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;

    @Test
    void userUpdatePreservesIdentityAndPersistsMappedFields() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").with(user("staff").roles("ADMIN")).with(csrf()))
                .apply(springSecurity()).build();
        String body = mvc.perform(post("/api/v1/users/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"reader","password":"password","firstName":"Before","lastName":"Reader","email":"before@example.com"}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(body).get("id").asLong();
        assertThat(userRepository.findById(id).orElseThrow().getUserStatus()).isEqualTo(UserStatus.ACTIVE);

        mvc.perform(patch("/api/v1/users/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":%d,"username":"reader","password":"updated","firstName":"After","lastName":"Updated",
                                 "email":"after@example.com","userStatus":"INACTIVE"}
                                """.formatted(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.firstName").value("After"))
                .andExpect(jsonPath("$.lastName").value("Updated"))
                .andExpect(jsonPath("$.email").value("after@example.com"));
        assertThat(userRepository.findById(id).orElseThrow().getUserStatus()).isEqualTo(UserStatus.INACTIVE);
    }

    @Test
    void publicCreationResponsesSupportBorrowingAndDetachedLoanResponses() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").with(user("staff").roles("ADMIN")).with(csrf()))
                .apply(springSecurity()).build();
        String bookBody = mvc.perform(post("/api/books/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Loan test book","author":"Author","quantity":1,"pageCount":100}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String bookId = objectMapper.readTree(bookBody).get("id").asString();
        String userBody = mvc.perform(post("/api/v1/users/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"reader","password":"password","firstName":"Test","lastName":"Reader","email":"reader@example.com"}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long userId = objectMapper.readTree(userBody).get("id").asLong();
        assertThat(userId).isPositive();

        String loanBody = mvc.perform(post("/api/v1/loans/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookId":"%s","userId":%d,"period":7}
                                """.formatted(bookId, userId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookCopyDTO.bookDTO.id").value(bookId))
                .andExpect(jsonPath("$.bookCopyDTO.bookDTO.title").value("Loan test book"))
                .andExpect(jsonPath("$.bookCopyDTO.bookStatus").value("LOANED"))
                .andExpect(jsonPath("$.user.id").value(userId))
                .andReturn().getResponse().getContentAsString();
        String loanId = objectMapper.readTree(loanBody).get("id").asString();

        // Each request completes its service transaction before JSON serialization.
        mvc.perform(get("/api/v1/loans/{id}", loanId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookCopyDTO.bookDTO.id").value(bookId))
                .andExpect(jsonPath("$.user.id").value(userId));
        mvc.perform(get("/api/v1/loans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].bookCopyDTO.bookDTO.id").value(bookId));
        mvc.perform(patch("/api/v1/loans/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"loanId":"%s","period":3}
                                """.formatted(loanId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookCopyDTO.bookDTO.id").value(bookId))
                .andExpect(jsonPath("$.user.id").value(userId));
    }
}
