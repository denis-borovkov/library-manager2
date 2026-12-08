package org.denisborovkov.librarymanager2;

import java.util.UUID;

import org.denisborovkov.librarymanager2.enums.ReaderStatus;
import org.denisborovkov.librarymanager2.repository.ReaderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;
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
    @Autowired private ReaderRepository readerRepository;

    @Test
    @Transactional
    void readerUpdatePreservesIdentityAndPersistsMappedFields() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").with(user("staff").roles("ADMIN")).with(csrf()))
                .apply(springSecurity()).build();
        String body = mvc.perform(post("/api/v1/readers/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"reader","password":"password","firstName":"Before","lastName":"Reader","email":"before@example.com"}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        UUID id = UUID.fromString(objectMapper.readTree(body).get("id").asString());
        assertThat(readerRepository.findById(id).orElseThrow().getUserAccount().getReaderStatus()).isEqualTo(ReaderStatus.ACTIVE);

        mvc.perform(patch("/api/v1/readers/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"%s","username":"reader","password":"updated","firstName":"After","lastName":"Updated",
                                 "email":"after@example.com","readerStatus":"INACTIVE"}
                                """.formatted(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.firstName").value("After"))
                .andExpect(jsonPath("$.lastName").value("Updated"))
                .andExpect(jsonPath("$.email").value("after@example.com"));
        assertThat(readerRepository.findById(id).orElseThrow().getUserAccount().getReaderStatus()).isEqualTo(ReaderStatus.ACTIVE);
    }

    @Test
    void publicCreationResponsesSupportBorrowingAndDetachedLoanResponses() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").with(user("staff").roles("ADMIN")).with(csrf()))
                .apply(springSecurity()).build();
        String bookBody = mvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Loan test book","author":"Author","quantity":1,"pageCount":100}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String bookId = objectMapper.readTree(bookBody).get("id").asString();
        String readerBody = mvc.perform(post("/api/v1/readers/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"borrower","password":"password","firstName":"Test","lastName":"Reader","email":"reader@example.com"}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String readerId = objectMapper.readTree(readerBody).get("id").asString();
        assertThat(UUID.fromString(readerId)).isNotNull();

        String loanBody = mvc.perform(post("/api/v1/loans/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookId":"%s","readerId":"%s","period":7}
                                """.formatted(bookId, readerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookCopyDTO.bookDTO.id").value(bookId))
                .andExpect(jsonPath("$.bookCopyDTO.bookDTO.totalBookCopies").value(1))
                .andExpect(jsonPath("$.bookCopyDTO.bookDTO.availableBookCopies").value(0))
                .andExpect(jsonPath("$.bookCopyDTO.bookDTO.title").value("Loan test book"))
                .andExpect(jsonPath("$.bookCopyDTO.bookCopyStatus").value("LOANED"))
                .andExpect(jsonPath("$.reader.id").value(readerId))
                .andReturn().getResponse().getContentAsString();
        String loanId = objectMapper.readTree(loanBody).get("id").asString();

        // Each request completes its service transaction before JSON serialization.
        mvc.perform(get("/api/v1/loans/{id}", loanId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookCopyDTO.bookDTO.id").value(bookId))
                .andExpect(jsonPath("$.reader.id").value(readerId));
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
                .andExpect(jsonPath("$.reader.id").value(readerId));
    }
}
