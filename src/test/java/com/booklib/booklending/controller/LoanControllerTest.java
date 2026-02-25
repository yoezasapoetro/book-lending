package com.booklib.booklending.controller;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.booklib.booklending.entity.Book;
import com.booklib.booklending.entity.Loan;
import com.booklib.booklending.entity.Member;
import com.booklib.booklending.model.request.LoanCheckoutRequest;
import com.booklib.booklending.model.request.LoanUpdate;
import com.booklib.booklending.repository.BookRepository;
import com.booklib.booklending.repository.LoanRepository;
import com.booklib.booklending.repository.MemberRepository;
import com.booklib.booklending.utils.HttpClientTestUtil;
import com.booklib.booklending.utils.IntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;

@IntegrationTest
class LoanControllerTest {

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

    private LoanUpdate testLoanUpdate;

    @BeforeEach
    void setUp() {
        loanRepository.deleteAll();
        memberRepository.deleteAll();
        bookRepository.deleteAll();

        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        testLoanUpdate = new LoanUpdate(
                1L,
                OffsetDateTime.now(),
                2,
                OffsetDateTime.now().plusDays(14)
        );
    }

    @Test
    void shouldCheckoutBook_WhenValidRequest() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        LoanCheckoutRequest request = new LoanCheckoutRequest(book.getId(), member.getId());

        // When & Then
        mockMvc.perform(HttpClientTestUtil.postWithApiKey("/api/v1/loans", objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookId").value(book.getId()))
                .andExpect(jsonPath("$.memberId").value(member.getId()));
    }

    @Test
    void shouldReturnBadRequest_WhenCheckoutBookWithInvalidData() throws Exception {
        // Given
        LoanCheckoutRequest invalidRequest = new LoanCheckoutRequest(null, null);

        // When & Then
        mockMvc.perform(HttpClientTestUtil.postWithApiKey("/api/v1/loans", objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnConflict_WhenCheckoutBookWithUnavailableBook() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 0)); // No copies available
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        LoanCheckoutRequest request = new LoanCheckoutRequest(book.getId(), member.getId());

        // When & Then
        mockMvc.perform(HttpClientTestUtil.postWithApiKey("/api/v1/loans", objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnBook_WhenValidReturnRequest() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        Loan loan = loanRepository.save(new Loan(book, member, OffsetDateTime.now().plusDays(7)));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.patchWithApiKey("/api/v1/loans/{id}/return", null, loan.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returnedAt").exists());
    }

    @Test
    void shouldReturnNotFound_WhenReturnBookNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.patchWithApiKey("/api/v1/loans/{id}/return", null, 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRenewBook_WhenValidRenewRequest() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        Loan loan = loanRepository.save(new Loan(book, member, OffsetDateTime.now().plusDays(7)));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.patchWithApiKey("/api/v1/loans/{id}/renewal", null, loan.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.renewalCount").value(1));
    }

    @Test
    void shouldReturnNotFound_WhenRenewBookNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.patchWithApiKey("/api/v1/loans/{id}/renewal", null, 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldUpdateLoan_WhenValidUpdateRequest() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        Loan loan = loanRepository.save(new Loan(book, member, OffsetDateTime.now().plusDays(7)));
        LoanUpdate updateRequest = new LoanUpdate(loan.getId(), OffsetDateTime.now(), 2, OffsetDateTime.now().plusDays(14));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.patchWithApiKey("/api/v1/loans/{id}", objectMapper.writeValueAsString(updateRequest), loan.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.renewalCount").value(2));
    }

    @Test
    void shouldReturnBadRequest_WhenUpdateLoanWithInvalidData() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        Loan loan = loanRepository.save(new Loan(book, member, OffsetDateTime.now().plusDays(7)));
        LoanUpdate invalidUpdate = new LoanUpdate(null, null, -1, null);

        // When & Then
        mockMvc.perform(HttpClientTestUtil.patchWithApiKey("/api/v1/loans/{id}", objectMapper.writeValueAsString(invalidUpdate), loan.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnNotFound_WhenUpdateLoanNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.patchWithApiKey("/api/v1/loans/{id}", objectMapper.writeValueAsString(testLoanUpdate), 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldGetLoanSummary_WhenValidRequest() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        Loan loan = loanRepository.save(new Loan(book, member, OffsetDateTime.now().plusDays(7)));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithMemberApiKey("/api/v1/loans/{id}/summary", loan.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookId").value(book.getId()))
                .andExpect(jsonPath("$.memberId").value(member.getId()))
                .andExpect(jsonPath("$.status").exists());
    }

    @Test
    void shouldReturnNotFound_WhenGetLoanSummaryNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithMemberApiKey("/api/v1/loans/{id}/summary", 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldGetLoanDetail_WhenValidRequest() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        Loan loan = loanRepository.save(new Loan(book, member, OffsetDateTime.now().plusDays(7)));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/loans/{id}/detail", loan.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookId").value(book.getId()))
                .andExpect(jsonPath("$.memberId").value(member.getId()))
                .andExpect(jsonPath("$.loanedAt").exists())
                .andExpect(jsonPath("$.dueDate").exists());
    }

    @Test
    void shouldReturnNotFound_WhenGetLoanDetailNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/loans/{id}/detail", 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldListLoans_WhenValidRequest() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        loanRepository.save(new Loan(book, member, OffsetDateTime.now().plusDays(7)));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/loans")
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].bookId").value(book.getId()))
                .andExpect(jsonPath("$.content[0].memberId").value(member.getId()));
    }
}
