package com.booklib.booklending.controller;

import java.time.OffsetDateTime;

import org.springframework.beans.factory.annotation.Autowired;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.booklib.booklending.entity.Book;
import com.booklib.booklending.entity.Loan;
import com.booklib.booklending.entity.Member;
import com.booklib.booklending.model.request.BookCreate;
import com.booklib.booklending.model.request.BookUpdate;
import com.booklib.booklending.repository.BookRepository;
import com.booklib.booklending.repository.LoanRepository;
import com.booklib.booklending.repository.MemberRepository;
import com.booklib.booklending.utils.HttpClientTestUtil;
import com.booklib.booklending.utils.IntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;

@IntegrationTest
class BookControllerTest {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private MemberRepository memberRepository;

    private BookCreate testBookCreate;
    private BookUpdate testBookUpdate;

    @BeforeEach
    void setUp() {
        loanRepository.deleteAll();
        memberRepository.deleteAll();
        bookRepository.deleteAll();

        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        testBookCreate = new BookCreate(
                "The Great Gatsby",
                "F. Scott Fitzgerald",
                "9780743273565",
                1925,
                5
        );

        testBookUpdate = new BookUpdate(
                "Updated Title",
                "Updated Author",
                "9780743273566",
                2020,
                10
        );
    }

    @Test
    void shouldReturnBooks_WhenListBooks() throws Exception {
        // Given
        Book book = new Book("The Great Gatsby", "F. Scott Fitzgerald", "9780743273565", 1925, 5);
        bookRepository.save(book);

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/books")
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].title").value("The Great Gatsby"));
    }

    @Test
    void shouldCreateBook_WhenValidRequest() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.postWithApiKey("/api/v1/books", objectMapper.writeValueAsString(testBookCreate)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("The Great Gatsby"))
                .andExpect(jsonPath("$.author").value("F. Scott Fitzgerald"))
                .andExpect(jsonPath("$.isbn").value("9780743273565"))
                .andExpect(jsonPath("$.publicationYear").value(1925))
                .andExpect(jsonPath("$.totalCopies").value(5));
    }

    @Test
    void shouldReturnBadRequest_WhenCreateBookWithInvalidData() throws Exception {
        // Given
        BookCreate invalidCreate = new BookCreate("", "", "", 0, 0);

        // When & Then
        mockMvc.perform(HttpClientTestUtil.postWithApiKey("/api/v1/books", objectMapper.writeValueAsString(invalidCreate)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnConflict_WhenCreateBookWithDuplicateIsbn() throws Exception {
        // Given
        bookRepository.save(new Book("Existing Book", "Author", "9780743273565", 2020, 1));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.postWithApiKey("/api/v1/books", objectMapper.writeValueAsString(testBookCreate)))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldUpdateBook_WhenValidRequest() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Original Title", "Original Author", "9780743273565", 1925, 5));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.putWithApiKey("/api/v1/books/{id}", objectMapper.writeValueAsString(testBookUpdate), book.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Title"));
    }

    @Test
    void shouldReturnNotFound_WhenUpdateBookNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.putWithApiKey("/api/v1/books/{id}", objectMapper.writeValueAsString(testBookUpdate), 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnBadRequest_WhenUpdateBookWithInvalidData() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        BookUpdate invalidUpdate = new BookUpdate("", "", "", 0, -1);

        // When & Then
        mockMvc.perform(HttpClientTestUtil.putWithApiKey("/api/v1/books/{id}", objectMapper.writeValueAsString(invalidUpdate), book.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldDeleteBook_WhenNoActiveLoans() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.deleteWithApiKey("/api/v1/books/{id}", book.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturnConflict_WhenDeleteBookWithActiveLoans() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        Loan activeLoan = new Loan(book, member, OffsetDateTime.now().plusDays(7));
        loanRepository.save(activeLoan);

        // When & Then
        mockMvc.perform(HttpClientTestUtil.deleteWithApiKey("/api/v1/books/{id}", book.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnNotFound_WhenDeleteBookNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.deleteWithApiKey("/api/v1/books/{id}", 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnBookDetail_WhenGetBookDetail() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/books/{id}", book.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Title"));
    }

    @Test
    void shouldReturnNotFound_WhenGetBookDetailNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/books/{id}", 999L))
                .andExpect(status().isNotFound());
    }
}
