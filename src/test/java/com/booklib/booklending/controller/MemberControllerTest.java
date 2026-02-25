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
import com.booklib.booklending.model.request.MemberCreate;
import com.booklib.booklending.model.request.MemberUpdate;
import com.booklib.booklending.repository.BookRepository;
import com.booklib.booklending.repository.LoanRepository;
import com.booklib.booklending.repository.MemberRepository;
import com.booklib.booklending.utils.HttpClientTestUtil;
import com.booklib.booklending.utils.IntegrationTest;

import com.fasterxml.jackson.databind.ObjectMapper;

@IntegrationTest
class MemberControllerTest {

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

    private MemberCreate testMemberCreate;
    private MemberUpdate testMemberUpdate;

    @BeforeEach
    void setUp() {
        loanRepository.deleteAll();
        memberRepository.deleteAll();
        bookRepository.deleteAll();

        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        testMemberCreate = new MemberCreate(
                "John Doe",
                "john@example.com"
        );

        testMemberUpdate = new MemberUpdate(
                "Jane Smith",
                "jane@example.com"
        );
    }

    @Test
    void shouldRegisterMember_WhenValidRequest() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.postWithApiKey("/api/v1/members", objectMapper.writeValueAsString(testMemberCreate)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("John Doe"))
                .andExpect(jsonPath("$.email").value("john@example.com"));
    }

    @Test
    void shouldReturnBadRequest_WhenRegisterMemberWithInvalidData() throws Exception {
        // Given
        MemberCreate invalidCreate = new MemberCreate("", "");

        // When & Then
        mockMvc.perform(HttpClientTestUtil.postWithApiKey("/api/v1/members", objectMapper.writeValueAsString(invalidCreate)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnConflict_WhenRegisterMemberWithDuplicateEmail() throws Exception {
        // Given
        memberRepository.save(new Member("Existing Member", "john@example.com"));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.postWithApiKey("/api/v1/members", objectMapper.writeValueAsString(testMemberCreate)))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldGetMember_WhenValidRequest() throws Exception {
        // Given
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/members/{id}", member.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("John Doe"))
                .andExpect(jsonPath("$.email").value("john@example.com"));
    }

    @Test
    void shouldReturnNotFound_WhenGetMemberNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/members/{id}", 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldListMembers_WhenValidRequest() throws Exception {
        // Given
        memberRepository.save(new Member("John Doe", "john@example.com"));
        memberRepository.save(new Member("Jane Smith", "jane@example.com"));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/members")
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    @Test
    void shouldUpdateMember_WhenValidRequest() throws Exception {
        // Given
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.putWithApiKey("/api/v1/members/{id}", objectMapper.writeValueAsString(testMemberUpdate), member.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jane Smith"))
                .andExpect(jsonPath("$.email").value("jane@example.com"));
    }

    @Test
    void shouldReturnBadRequest_WhenUpdateMemberWithInvalidData() throws Exception {
        // Given
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        MemberUpdate invalidUpdate = new MemberUpdate("", "");

        // When & Then
        mockMvc.perform(HttpClientTestUtil.putWithApiKey("/api/v1/members/{id}", objectMapper.writeValueAsString(invalidUpdate), member.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnConflict_WhenUpdateMemberWithDuplicateEmail() throws Exception {
        // Given
        memberRepository.save(new Member("John Doe", "john@example.com"));
        Member member = memberRepository.save(new Member("Jane Smith", "jane@example.com"));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.putWithApiKey("/api/v1/members/{id}", objectMapper.writeValueAsString(testMemberCreate), member.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnNotFound_WhenUpdateMemberNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.putWithApiKey("/api/v1/members/{id}", objectMapper.writeValueAsString(testMemberUpdate), 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldDeleteMember_WhenNoActiveLoans() throws Exception {
        // Given
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.deleteWithApiKey("/api/v1/members/{id}", member.getId()))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturnConflict_WhenDeleteMemberWithActiveLoans() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));
        Loan activeLoan = new Loan(book, member, OffsetDateTime.now().plusDays(7));
        loanRepository.save(activeLoan);

        // When & Then
        mockMvc.perform(HttpClientTestUtil.deleteWithApiKey("/api/v1/members/{id}", member.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnNotFound_WhenDeleteMemberNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.deleteWithApiKey("/api/v1/members/{id}", 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldClearPenalty_WhenValidRequest() throws Exception {
        // Given
        Member member = memberRepository.save(new Member("John Doe", "john@example.com"));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.patchWithApiKey("/api/v1/members/{id}/clear-penalty", null, member.getId()))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturnNotFound_WhenClearPenaltyNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.patchWithApiKey("/api/v1/members/{id}/clear-penalty", null, 999L))
                .andExpect(status().isNotFound());
    }
}
