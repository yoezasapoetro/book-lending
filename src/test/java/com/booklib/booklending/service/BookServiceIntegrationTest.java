package com.booklib.booklending.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.booklib.booklending.entity.Book;
import com.booklib.booklending.entity.Loan;
import com.booklib.booklending.entity.Member;
import com.booklib.booklending.exception.BusinessRuleException;
import com.booklib.booklending.exception.ResourceNotFoundException;
import com.booklib.booklending.model.enumeration.BookStatus;
import com.booklib.booklending.model.enumeration.MemberStatus;
import com.booklib.booklending.model.request.BookCreate;
import com.booklib.booklending.model.request.BookUpdate;
import com.booklib.booklending.model.response.BookDetail;
import com.booklib.booklending.model.response.PublicBook;
import com.booklib.booklending.repository.BookRepository;
import com.booklib.booklending.repository.LoanRepository;
import com.booklib.booklending.repository.MemberRepository;
import com.booklib.booklending.utils.IntegrationTest;

@IntegrationTest
class BookServiceIntegrationTest {

    @Autowired
    private BookService bookService;

    @Autowired
    private LoanRepository loanRepository;
    
    @Autowired
    private BookRepository bookRepository;
    
    @Autowired
    private MemberRepository memberRepository;

    private BookCreate testBookCreate = new BookCreate(
            "The Great Gatsby",
            "F. Scott Fitzgerald",
            "9780743273565",
            1925,
            5
    );

    private BookUpdate testBookUpdate = new BookUpdate(
            "Updated Title",
            "Updated Author",
            "9780743273566",
            2020,
            10
    );

    @Test
    void shouldCreateBook_WhenBookCreateIsValid() {
        // When
        BookDetail result = bookService.createBook(testBookCreate);

        // Then
        assertNotNull(result);
        assertEquals(testBookCreate.title(), result.title());
        assertEquals(testBookCreate.author(), result.author());
        assertEquals(testBookCreate.isbn(), result.isbn());
        assertEquals(testBookCreate.publicationYear(), result.publicationYear());
        assertEquals(testBookCreate.totalCopies(), result.totalCopies());
        assertEquals(BookStatus.AVAILABLE, result.status());
    }

    @Test
    void shouldThrowError_WhenCreatingBookWithDuplicateIsbn() {
        // Given
        bookService.createBook(testBookCreate); // create first

        // When & Then
        BusinessRuleException exception = assertThrows(
                BusinessRuleException.class,
                () -> bookService.createBook(testBookCreate)
        );
        assertEquals("Book with ISBN 9780743273565 already exists", exception.getMessage());
    }

    @Test
    void shouldUpdateBook_WhenBookUpdateIsValid() {
        // Given
        BookDetail created = bookService.createBook(testBookCreate);

        // When
        BookDetail result = bookService.updateBook(created.id(), testBookUpdate);

        // Then
        assertNotNull(result);
        assertEquals(testBookUpdate.title(), result.title());
        assertEquals(testBookUpdate.author(), result.author());
        assertEquals(testBookUpdate.isbn(), result.isbn());
        assertEquals(testBookUpdate.publicationYear(), result.publicationYear());
        assertEquals(testBookUpdate.totalCopies(), result.totalCopies());
    }

    @Test
    void shouldThrowError_WhenUpdatingBookNotFound() {
        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> bookService.updateBook(999L, testBookUpdate)
        );
        assertEquals("Book not found with id: 999", exception.getMessage());
    }

    @Test
    void shouldDeleteBook_WhenNoActiveLoans() {
        // Given
        BookDetail created = bookService.createBook(testBookCreate);
        // No active loans for this book (default case)

        // When
        bookService.deleteBook(created.id());

        // Then
        // Verify book is deleted (soft delete)
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> bookService.getBookDetail(created.id())
        );
        assertEquals("Book not found with id: " + created.id(), exception.getMessage());
    }

    @Test
    void shouldThrowError_WhenDeletingBookWithActiveLoans() {
        // Given
        BookDetail created = bookService.createBook(testBookCreate);
        
        // Create a member and an active loan for this book
        Member member = new Member();
        member.setName("Test Member");
        member.setEmail("test@example.com");
        member.setStatus(MemberStatus.ACTIVE);
        member = memberRepository.save(member);
        
        Book book = bookRepository.findById(created.id()).orElseThrow();
        
        Loan loan = new Loan();
        loan.setBook(book);
        loan.setMember(member);
        loan.setBorrowedAt(java.time.OffsetDateTime.now());
        loan.setDueDate(java.time.OffsetDateTime.now().plusDays(14));
        loanRepository.save(loan);

        // When & Then
        BusinessRuleException exception = assertThrows(
                BusinessRuleException.class,
                () -> bookService.deleteBook(created.id())
        );
        assertEquals("Cannot delete book with active loans", exception.getMessage());
    }

    @Test
    void shouldReturnBookDetail_WhenGetBookDetailCalled() {
        // Given
        BookDetail created = bookService.createBook(testBookCreate);

        // When
        BookDetail result = bookService.getBookDetail(created.id());

        // Then
        assertNotNull(result);
        assertEquals(created, result);
    }

    @Test
    void shouldReturnPublicBook_WhenGetPublicBookCalled() {
        // Given
        BookDetail created = bookService.createBook(testBookCreate);

        // When
        PublicBook result = bookService.getPublicBook(created.id());

        // Then
        assertNotNull(result);
        assertEquals(created.id(), result.id());
        assertEquals(created.title(), result.title());
    }

    @Test
    void shouldReturnDetailPage_WhenListBooksDetailCalled() {
        // Given
        bookService.createBook(testBookCreate);
        Pageable pageable = PageRequest.of(0, 10);

        // When
        Page<BookDetail> result = bookService.listBooksDetail(pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void shouldReturnPublicPage_WhenListPublicBooksCalled() {
        // Given
        bookService.createBook(testBookCreate);
        Pageable pageable = PageRequest.of(0, 10);

        // When
        Page<PublicBook> result = bookService.listPublicBooks(pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }
}
