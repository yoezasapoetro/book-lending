package com.booklib.booklending.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.booklib.booklending.entity.Book;
import com.booklib.booklending.entity.Member;
import com.booklib.booklending.exception.BusinessRuleException;
import com.booklib.booklending.exception.ResourceNotFoundException;
import com.booklib.booklending.model.enumeration.BookStatus;
import com.booklib.booklending.model.enumeration.MemberStatus;
import com.booklib.booklending.model.request.LoanCheckoutRequest;
import com.booklib.booklending.model.request.LoanUpdate;
import com.booklib.booklending.model.response.LoanDetail;
import com.booklib.booklending.model.response.LoanSummary;
import com.booklib.booklending.repository.BookRepository;
import com.booklib.booklending.repository.MemberRepository;
import com.booklib.booklending.utils.IntegrationTest;

@IntegrationTest
class LoanServiceIntegrationTest {

    @Autowired
    private LoanService loanService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BookRepository bookRepository;

    private Member testMember;
    private Book testBook;

    @BeforeEach
    void setUp() {
        testMember = new Member("Test Member", "test@example.com");
        testMember.setStatus(MemberStatus.ACTIVE);
        testMember = memberRepository.save(testMember);

        testBook = new Book("Test Book", "Test Author", "1234567890", 2023, 5);
        testBook.setAvailableCopies(3);
        testBook.setTotalCopies(5);
        testBook.setStatus(BookStatus.AVAILABLE);
        testBook = bookRepository.save(testBook);
    }

    @Test
    void shouldCheckoutBookSuccessfully() {
        // Given
        LoanCheckoutRequest request = new LoanCheckoutRequest(testBook.getId(), testMember.getId());

        // When
        LoanDetail result = loanService.checkout(request);

        // Then
        assertNotNull(result);
        assertEquals(testBook.getId(), result.bookId());
        assertEquals(testMember.getId(), result.memberId());
        assertNotNull(result.loanedAt());
        assertNotNull(result.dueDate());
        assertEquals(0, result.renewalCount());

        // Verify book availability updated
        Book updatedBook = bookRepository.findById(testBook.getId()).orElseThrow();
        assertEquals(2, updatedBook.getAvailableCopies());
    }

    @Test
    void shouldThrowExceptionWhenMemberNotFound() {
        // Given
        LoanCheckoutRequest request = new LoanCheckoutRequest(testBook.getId(), 999L);

        // When & Then
        ResourceNotFoundException exception = assertThrows(
            ResourceNotFoundException.class,
            () -> loanService.checkout(request)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
    }

    @Test
    void shouldThrowExceptionWhenMemberNotActive() {
        // Given
        testMember.setStatus(MemberStatus.SUSPENDED);
        memberRepository.save(testMember);
        LoanCheckoutRequest request = new LoanCheckoutRequest(testBook.getId(), testMember.getId());

        // When & Then
        BusinessRuleException exception = assertThrows(
            BusinessRuleException.class,
            () -> loanService.checkout(request)
        );
        assertEquals("Member is not active or is suspended", exception.getMessage());
    }

    @Test
    void shouldThrowExceptionWhenBookNotAvailable() {
        // Given
        testBook.setAvailableCopies(0);
        bookRepository.save(testBook);
        LoanCheckoutRequest request = new LoanCheckoutRequest(testBook.getId(), testMember.getId());

        // When & Then
        BusinessRuleException exception = assertThrows(
            BusinessRuleException.class,
            () -> loanService.checkout(request)
        );
        assertEquals("Book is not available for checkout", exception.getMessage());
    }

    @Test
    void shouldReturnBookSuccessfully() {
        // Given
        LoanCheckoutRequest checkoutRequest = new LoanCheckoutRequest(testBook.getId(), testMember.getId());
        LoanDetail loan = loanService.checkout(checkoutRequest);

        // When
        LoanDetail result = loanService.returnBook(loan.id());

        // Then
        assertNotNull(result);
        assertNotNull(result.returnedAt());

        // Verify book availability updated
        Book updatedBook = bookRepository.findById(testBook.getId()).orElseThrow();
        assertEquals(3, updatedBook.getAvailableCopies());
    }

    @Test
    void shouldRenewLoanSuccessfully() {
        // Given
        LoanCheckoutRequest checkoutRequest = new LoanCheckoutRequest(testBook.getId(), testMember.getId());
        LoanDetail loan = loanService.checkout(checkoutRequest);

        // When
        LoanDetail result = loanService.renewLoan(loan.id());

        // Then
        assertNotNull(result);
        assertEquals(1, result.renewalCount());
    }

    @Test
    void shouldUpdateLoanSuccessfully() {
        // Given
        LoanCheckoutRequest checkoutRequest = new LoanCheckoutRequest(testBook.getId(), testMember.getId());
        LoanDetail loan = loanService.checkout(checkoutRequest);
        LoanUpdate request = new LoanUpdate(loan.id(), OffsetDateTime.now(), null, OffsetDateTime.now().plusDays(7));

        // When
        LoanDetail result = loanService.updateLoan(loan.id(), request);

        // Then
        assertNotNull(result);
        assertEquals(request.returnedAt(), result.returnedAt());
        assertEquals(request.dueDate(), result.dueDate());
    }

    @Test
    void shouldGetLoanSummarySuccessfully() {
        // Given
        LoanCheckoutRequest checkoutRequest = new LoanCheckoutRequest(testBook.getId(), testMember.getId());
        LoanDetail loan = loanService.checkout(checkoutRequest);

        // When
        LoanSummary result = loanService.getLoanSummary(loan.id());

        // Then
        assertNotNull(result);
        assertEquals(loan.id(), result.id());
        assertEquals(testBook.getId(), result.bookId());
        assertEquals(testMember.getId(), result.memberId());
        assertEquals("ACTIVE", result.status());
    }

    @Test
    void shouldGetLoanDetailSuccessfully() {
        // Given
        LoanCheckoutRequest checkoutRequest = new LoanCheckoutRequest(testBook.getId(), testMember.getId());
        LoanDetail loan = loanService.checkout(checkoutRequest);

        // When
        LoanDetail result = loanService.getLoanDetail(loan.id());

        // Then
        assertNotNull(result);
        assertEquals(loan.id(), result.id());
        assertEquals(testBook.getId(), result.bookId());
        assertEquals(testMember.getId(), result.memberId());
        assertEquals(0, result.renewalCount());
    }

    @Test
    void shouldListLoansSummarySuccessfully() {
        // Given
        LoanCheckoutRequest checkoutRequest = new LoanCheckoutRequest(testBook.getId(), testMember.getId());
        loanService.checkout(checkoutRequest);

        Pageable pageable = PageRequest.of(0, 20);

        // When
        Page<LoanSummary> result = loanService.listLoansSummary(pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
    }

    @Test
    void shouldListLoansDetailSuccessfully() {
        // Given
        LoanCheckoutRequest checkoutRequest = new LoanCheckoutRequest(testBook.getId(), testMember.getId());
        loanService.checkout(checkoutRequest);

        Pageable pageable = PageRequest.of(0, 20);

        // When
        Page<LoanDetail> result = loanService.listLoansDetail(pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
    }

    @Test
    void shouldThrowExceptionWhenLoanNotFound() {
        // Given
        Long nonExistentId = 999L;

        // When & Then
        ResourceNotFoundException exception = assertThrows(
            ResourceNotFoundException.class,
            () -> loanService.getLoanSummary(nonExistentId)
        );
        assertTrue(exception.getMessage().contains("Loan not found with id: 999"));
    }
}
