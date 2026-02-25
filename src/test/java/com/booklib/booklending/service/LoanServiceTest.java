package com.booklib.booklending.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.booklib.booklending.config.BookLendingConfiguration;
import com.booklib.booklending.entity.Book;
import com.booklib.booklending.entity.Loan;
import com.booklib.booklending.entity.Member;
import com.booklib.booklending.exception.BusinessRuleException;
import com.booklib.booklending.exception.ResourceNotFoundException;
import com.booklib.booklending.model.enumeration.MemberStatus;
import com.booklib.booklending.model.request.LoanCheckoutRequest;
import com.booklib.booklending.model.request.LoanUpdate;
import com.booklib.booklending.model.response.LoanDetail;
import com.booklib.booklending.model.response.LoanSummary;
import com.booklib.booklending.repository.LoanRepository;
import com.booklib.booklending.repository.MemberRepository;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock
    private LoanRepository loanRepository;
    
    @Mock
    private MemberRepository memberRepository;
    
    @Mock
    private BookService bookService;
    
    @Mock
    private BookLendingConfiguration config;
    
    @Mock
    private MeterRegistry meterRegistry;
    
    @Mock
    private Counter counter;
    
    @InjectMocks
    private LoanService loanService;

    private Member testMember;
    private Book testBook;
    private Loan testLoan;

    @BeforeEach()
    void setUp() {
        testMember = new Member();
        testMember.setId(1L);
        testMember.setStatus(MemberStatus.ACTIVE);
        
        testBook = new Book();
        testBook.setId(1L);
        testBook.setTitle("Test Book");
        
        testLoan = new Loan();
        testLoan.setId(1L);
        testLoan.setMember(testMember);
        testLoan.setBook(testBook);
        
        // Configure MeterRegistry mock with lenient stubs
        lenient().when(meterRegistry.counter("library_loans_total", "type", "checkout")).thenReturn(counter);
        lenient().when(meterRegistry.counter("library_loans_total", "type", "renewal")).thenReturn(counter);
        lenient().when(meterRegistry.counter("library_loans_total", "type", "return")).thenReturn(counter);
    }

    @AfterEach
    void tearDown() {
        testMember = null;
        testBook = null;
        testLoan = null;
    }

    @Test
    void shouldCheckoutBookSuccessfully() {
        // Given
        LoanCheckoutRequest request = new LoanCheckoutRequest(1L, 1L);
        testBook.setAvailableCopies(1);
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));
        when(bookService.getBookEntityById(1L)).thenReturn(testBook);
        when(loanRepository.countByMemberIdAndReturnedAtIsNull(1L)).thenReturn(0L);
        when(config.getMaxLoansPerMember()).thenReturn(5);
        when(loanRepository.save(any(Loan.class))).thenReturn(testLoan);

        // When
        LoanDetail result = loanService.checkout(request);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        verify(loanRepository).save(any(Loan.class));
        verify(meterRegistry).counter("library_loans_total", "type", "checkout");
    }

    @Test
    void shouldThrowExceptionWhenMemberNotFound() {
        // Given
        LoanCheckoutRequest request = new LoanCheckoutRequest(1L, 1L);
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.empty());

        // When & Then
        ResourceNotFoundException exception = assertThrows(
            ResourceNotFoundException.class,
            () -> loanService.checkout(request)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 1"));
    }

    @Test
    void shouldThrowExceptionWhenMemberNotActive() {
        // Given
        testMember.setStatus(MemberStatus.SUSPENDED);
        LoanCheckoutRequest request = new LoanCheckoutRequest(1L, 1L);
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));

        // When & Then
        BusinessRuleException exception = assertThrows(
            BusinessRuleException.class,
            () -> loanService.checkout(request)
        );
        assertEquals("Member is not active or is suspended", exception.getMessage());
    }

    @Test
    void shouldThrowExceptionWhenMemberPenalized() {
        // Given
        OffsetDateTime penaltyTime = OffsetDateTime.now().plusDays(7);
        testMember.setPenaltyUntil(penaltyTime);
        LoanCheckoutRequest request = new LoanCheckoutRequest(1L, 1L);
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));

        // When & Then
        BusinessRuleException exception = assertThrows(
            BusinessRuleException.class,
            () -> loanService.checkout(request)
        );
        assertEquals("Member is not active or is suspended", exception.getMessage());
    }

    @Test
    void shouldThrowExceptionWhenMaxLoansReached() {
        // Given
        LoanCheckoutRequest request = new LoanCheckoutRequest(1L, 1L);
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));
        when(loanRepository.countByMemberIdAndReturnedAtIsNull(1L)).thenReturn(5L);
        when(config.getMaxLoansPerMember()).thenReturn(5);

        // When & Then
        BusinessRuleException exception = assertThrows(
            BusinessRuleException.class,
            () -> loanService.checkout(request)
        );
        assertEquals("Member has reached maximum loans (5)", exception.getMessage());
    }

    @Test
    void shouldThrowExceptionWhenBookNotAvailable() {
        // Given
        testBook.setAvailableCopies(0);
        LoanCheckoutRequest request = new LoanCheckoutRequest(1L, 1L);
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));
        when(bookService.getBookEntityById(1L)).thenReturn(testBook);
        when(loanRepository.countByMemberIdAndReturnedAtIsNull(1L)).thenReturn(0L);
        when(config.getMaxLoansPerMember()).thenReturn(5);

        // When & Then
        BusinessRuleException exception = assertThrows(
            BusinessRuleException.class,
            () -> loanService.checkout(request)
        );
        assertEquals("Book is not available for checkout", exception.getMessage());
    }

    @Test
    void shouldUpdateLoanSuccessfully() {
        // Given
        testBook.setAvailableCopies(1);
        LoanUpdate request = new LoanUpdate(1L, OffsetDateTime.now(), null, OffsetDateTime.now().plusDays(7));
        when(loanRepository.findById(1L)).thenReturn(Optional.of(testLoan));
        when(loanRepository.save(any(Loan.class))).thenReturn(testLoan);

        // When
        LoanDetail result = loanService.updateLoan(1L, request);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        verify(loanRepository).save(any(Loan.class));
    }

    @Test
    void shouldThrowExceptionWhenUpdatingReturnedLoan() {
        // Given
        testLoan.setReturnedAt(OffsetDateTime.now());
        LoanUpdate request = new LoanUpdate(1L, OffsetDateTime.now(), null, OffsetDateTime.now().plusDays(7));
        when(loanRepository.findById(1L)).thenReturn(Optional.of(testLoan));

        // When & Then
        BusinessRuleException exception = assertThrows(
            BusinessRuleException.class,
            () -> loanService.updateLoan(1L, request)
        );
        assertEquals("Loan already returned", exception.getMessage());
    }

    @Test
    void shouldGetLoanSummarySuccessfully() {
        // Given
        when(loanRepository.findById(1L)).thenReturn(Optional.of(testLoan));

        // When
        LoanSummary result = loanService.getLoanSummary(1L);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(1L, result.bookId());
        assertEquals(1L, result.memberId());
        assertEquals("ACTIVE", result.status());
    }

    @Test
    void shouldGetLoanDetailSuccessfully() {
        // Given
        when(loanRepository.findById(1L)).thenReturn(Optional.of(testLoan));

        // When
        LoanDetail result = loanService.getLoanDetail(1L);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(1L, result.bookId());
        assertEquals(1L, result.memberId());
        assertEquals(0, result.renewalCount());
    }

    @Test
    void shouldListLoansSummarySuccessfully() {
        // Given
        List<Loan> loans = List.of(testLoan);
        Page<Loan> loanPage = new PageImpl<>(loans);
        Pageable pageable = org.springframework.data.domain.PageRequest.of(0, 20);
        when(loanRepository.findAll(pageable)).thenReturn(loanPage);

        // When
        Page<LoanSummary> result = loanService.listLoansSummary(pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void shouldListLoansDetailSuccessfully() {
        // Given
        List<Loan> loans = List.of(testLoan);
        Page<Loan> loanPage = new PageImpl<>(loans);
        Pageable pageable = org.springframework.data.domain.PageRequest.of(0, 20);
        when(loanRepository.findAll(pageable)).thenReturn(loanPage);

        // When
        Page<LoanDetail> result = loanService.listLoansDetail(pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void shouldThrowExceptionWhenLoanNotFound() {
        // Given
        when(loanRepository.findById(1L)).thenReturn(Optional.empty());

        // When & Then
        ResourceNotFoundException exception = assertThrows(
            ResourceNotFoundException.class,
            () -> loanService.getLoanSummary(1L)
        );
        assertTrue(exception.getMessage().contains("Loan not found with id: 1"));
    }
}
