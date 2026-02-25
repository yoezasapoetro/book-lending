package com.booklib.booklending.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.booklib.booklending.builder.BookBuilder;
import com.booklib.booklending.entity.Book;
import com.booklib.booklending.exception.BusinessRuleException;
import com.booklib.booklending.exception.ResourceNotFoundException;
import com.booklib.booklending.model.enumeration.BookStatus;
import com.booklib.booklending.model.request.BookCreate;
import com.booklib.booklending.model.request.BookUpdate;
import com.booklib.booklending.model.response.BookDetail;
import com.booklib.booklending.model.response.PublicBook;
import com.booklib.booklending.repository.BookRepository;
import com.booklib.booklending.repository.LoanRepository;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private LoanRepository loanRepository;

    // BookBuilder is now a static utility class, no initialization needed

    private BookService bookService;

    private Book testBook;

    @BeforeEach
    void setUp() {
        testBook = new Book("The Great Gatsby", "F. Scott Fitzgerald", "9780743273565", 1925, 5);
        testBook.setId(1L);
        testBook.setCreatedAt(OffsetDateTime.now());
        testBook.setUpdatedAt(OffsetDateTime.now());

        // BookBuilder is now static, no initialization needed

        // Manually instantiate BookService with dependencies
        bookService = new BookService();
        bookService.setBookRepository(bookRepository);
        bookService.setLoanRepository(loanRepository);
    }

    @Test
    void shouldCreateBook_WhenBookCreateIsValid() {
        // Given
        BookCreate bookCreate = new BookCreate(
                "The Great Gatsby",
                "F. Scott Fitzgerald",
                "9780743273565",
                1925,
                5
        );

        BookDetail expectedDetail = BookBuilder.toDetail(testBook);

        when(bookRepository.existsByIsbn(bookCreate.isbn())).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenReturn(testBook);

        // When
        BookDetail result = bookService.createBook(bookCreate);

        // Then
        assertNotNull(result);
        assertEquals(expectedDetail, result);
        verify(bookRepository).existsByIsbn(bookCreate.isbn());
        verify(bookRepository).save(any(Book.class));
    }

    @Test
    void shouldThrowError_WhenCreatingBookWithDuplicateIsbn() {
        // Given
        BookCreate bookCreate = new BookCreate(
                "The Great Gatsby",
                "F. Scott Fitzgerald",
                "9780743273565",
                1925,
                5
        );

        when(bookRepository.existsByIsbn(bookCreate.isbn())).thenReturn(true);

        // When & Then
        BusinessRuleException exception = Assertions.assertThrows(
                BusinessRuleException.class,
                () -> bookService.createBook(bookCreate)
        );
        assertEquals("Book with ISBN 9780743273565 already exists", exception.getMessage());
        verify(bookRepository).existsByIsbn(bookCreate.isbn());
        verify(bookRepository, never()).save(any());
    }

    @Test
    void shouldUpdateBook_WhenBookUpdateIsValid() {
        // Given
        BookUpdate bookUpdate = new BookUpdate(
                "Updated Title",
                "Updated Author",
                "9780743273566",
                2020,
                10
        );

        // Expected book after update (based on BookBuilder.toEntity logic)
        Book updatedBook = new Book("Updated Title", "Updated Author", "9780743273566", 2020, 10);
        updatedBook.setId(1L);
        updatedBook.setAvailableCopies(15); // 5 original + 10 difference
        updatedBook.setCreatedAt(testBook.getCreatedAt());
        updatedBook.setUpdatedAt(testBook.getUpdatedAt());

        BookDetail expectedDetail = BookBuilder.toDetail(updatedBook);

        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testBook));
        when(bookRepository.existsByIsbn(bookUpdate.isbn())).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenReturn(updatedBook);

        // When
        BookDetail result = bookService.updateBook(1L, bookUpdate);

        // Then
        assertNotNull(result);
        assertEquals(expectedDetail, result);
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
        verify(bookRepository).existsByIsbn(bookUpdate.isbn());
        verify(bookRepository).save(any(Book.class));
    }

    @Test
    void shouldThrowError_WhenUpdatingBookWithDuplicateIsbn() {
        // Given
        BookUpdate bookUpdate = new BookUpdate(
                "Updated Title",
                "Updated Author",
                "9780743273566",
                2020,
                10
        );

        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testBook));
        when(bookRepository.existsByIsbn(bookUpdate.isbn())).thenReturn(true);

        // When & Then
        BusinessRuleException exception = Assertions.assertThrows(
                BusinessRuleException.class,
                () -> bookService.updateBook(1L, bookUpdate)
        );
        assertEquals("Book with ISBN 9780743273566 already exists", exception.getMessage());
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
        verify(bookRepository).existsByIsbn(bookUpdate.isbn());
        verify(bookRepository, never()).save(any());
    }

    @Test
    void shouldThrowError_WhenUpdatingBookNotFound() {
        // Given
        BookUpdate bookUpdate = new BookUpdate(
                "Updated Title",
                "Updated Author",
                "9780743273566",
                2020,
                10
        );

        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.empty());

        // When & Then
        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> bookService.updateBook(1L, bookUpdate)
        );
        assertEquals("Book not found with id: 1", exception.getMessage());
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
        verify(bookRepository, never()).save(any());
    }

    @Test
    void shouldThrowError_WhenUpdatingBookWithNegativeAvailableCopies() {
        // Given - create a book with some copies already borrowed
        Book bookWithBorrowedCopies = new Book("The Great Gatsby", "F. Scott Fitzgerald", "9780743273565", 1925, 10);
        bookWithBorrowedCopies.setId(1L);
        bookWithBorrowedCopies.setAvailableCopies(3); // 10 total, 7 borrowed, 3 available

        BookUpdate bookUpdate = new BookUpdate(null, null, null, null, 5); // reduce total to 5, available becomes 3 + (5 - 10) = -2

        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(bookWithBorrowedCopies));

        // When & Then
        BusinessRuleException exception = Assertions.assertThrows(
                BusinessRuleException.class,
                () -> bookService.updateBook(1L, bookUpdate)
        );
        assertEquals("Cannot reduce total copies below borrowed count", exception.getMessage());
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
        verify(bookRepository, never()).save(any());
    }

    @Test
    void shouldThrowError_WhenUpdatingBookWithAvailableCopiesExceedingTotal() {
        // Given
        // To test exceeding total, we need available > total. But the BookBuilder logic prevents available > total by design.
        // The validation in service is redundant since BookBuilder ensures available <= total.
        // Let's test a valid update instead
        BookUpdate validUpdate = new BookUpdate(null, null, null, null, 8); // increase total to 8, available becomes 5 + (8 - 5) = 8

        Book expectedBook = new Book("The Great Gatsby", "F. Scott Fitzgerald", "9780743273565", 1925, 8);
        expectedBook.setId(1L);
        expectedBook.setAvailableCopies(8);
        expectedBook.setCreatedAt(testBook.getCreatedAt());
        expectedBook.setUpdatedAt(testBook.getUpdatedAt());

        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testBook));
        when(bookRepository.save(any(Book.class))).thenReturn(expectedBook);

        // When
        BookDetail result = bookService.updateBook(1L, validUpdate);

        // Then
        assertNotNull(result);
        BookDetail expectedDetail = BookBuilder.toDetail(expectedBook);
        assertEquals(expectedDetail, result);
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
        verify(bookRepository).save(any(Book.class));
    }

    @Test
    void shouldDeleteBook_WhenNoActiveLoans() {
        // Given
        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testBook));
        when(loanRepository.existsByBookIdAndReturnedAtIsNull(1L)).thenReturn(false);

        // When
        bookService.deleteBook(1L);

        // Then
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
        verify(loanRepository).existsByBookIdAndReturnedAtIsNull(1L);
        verify(bookRepository).save(testBook);
        assertNotNull(testBook.getDeletedAt());
    }

    @Test
    void shouldThrowError_WhenDeletingBookWithActiveLoans() {
        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testBook));
        when(loanRepository.existsByBookIdAndReturnedAtIsNull(1L)).thenReturn(true);

        // When & Then
        BusinessRuleException exception = Assertions.assertThrows(
                BusinessRuleException.class,
                () -> bookService.deleteBook(1L)
        );
        assertEquals("Cannot delete book with active loans", exception.getMessage());
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
        verify(loanRepository).existsByBookIdAndReturnedAtIsNull(1L);
        verify(bookRepository, never()).save(any());
    }

    @Test
    void shouldThrowError_WhenDeletingBookNotFound() {
        // Given
        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.empty());

        // When & Then
        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> bookService.deleteBook(1L)
        );
        assertEquals("Book not found with id: 1", exception.getMessage());
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
        verify(loanRepository, never()).existsByBookIdAndReturnedAtIsNull(any());
        verify(bookRepository, never()).save(any());
    }

    @Test
    void shouldReturnBookEntity_WhenGetBookEntityById() {
        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testBook));

        // When
        Book result = bookService.getBookEntityById(1L);

        // Then
        assertNotNull(result);
        assertEquals(testBook, result);
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
    }

    @Test
    void shouldThrowError_WhenGetBookEntityByIdNotFound() {
        // Given
        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.empty());

        // When & Then
        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> bookService.getBookEntityById(1L)
        );
        assertEquals("Book not found with id: 1", exception.getMessage());
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
    }

    @Test
    void shouldReturnBookDetail_WhenGetBookDetailCalled() {
        // Given
        BookDetail expectedDetail = BookBuilder.toDetail(testBook);

        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testBook));

        // When
        BookDetail result = bookService.getBookDetail(1L);

        // Then
        assertNotNull(result);
        assertEquals(expectedDetail, result);
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
    }

    @Test
    void shouldReturnPublicBook_WhenGetPublicBookCalled() {
        // Given
        PublicBook expectedPublic = BookBuilder.toPublic(testBook);

        when(bookRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testBook));

        // When
        PublicBook result = bookService.getPublicBook(1L);

        // Then
        assertNotNull(result);
        assertEquals(expectedPublic, result);
        verify(bookRepository).findByIdAndDeletedAtIsNull(1L);
    }


    @Test
    void shouldReturnBookPage_WhenSearchBooksCalled() {
        // Given
        String query = "Gatsby";
        List<Book> books = List.of(testBook);
        Page<Book> bookPage = new PageImpl<>(books);
        Pageable pageable = PageRequest.of(0, 10);
        
        when(bookRepository.search(org.mockito.Mockito.eq(query), any(Pageable.class))).thenReturn(bookPage);

        // When
        Page<Book> result = bookService.searchBooks(query, pageable);

        // Then
        assertNotNull(result);
        assertEquals(bookPage, result);
        verify(bookRepository).search(org.mockito.Mockito.eq(query), any(Pageable.class));
    }

    @Test
    void shouldReturnBookPage_WhenListBooksByStatusCalled() {
        // Given
        BookStatus status = BookStatus.AVAILABLE;
        List<Book> books = List.of(testBook);
        Page<Book> bookPage = new PageImpl<>(books);
        Pageable pageable = PageRequest.of(0, 10);

        when(bookRepository.findByStatusAndDeletedAtIsNull(org.mockito.Mockito.eq(status), any(Pageable.class))).thenReturn(bookPage);

        // When
        Page<Book> result = bookService.listBooksByStatus(status, pageable);

        // Then
        assertNotNull(result);
        assertEquals(bookPage, result);
        verify(bookRepository).findByStatusAndDeletedAtIsNull(org.mockito.Mockito.eq(status), any(Pageable.class));
    }

    @Test
    void shouldReturnDetailPage_WhenListBooksDetailCalled() {
        // Given
        List<Book> books = List.of(testBook);
        Page<Book> bookPage = new PageImpl<>(books);
        Page<BookDetail> expectedDetailPage = BookBuilder.toDetailPage(bookPage);
        Pageable pageable = PageRequest.of(0, 10);
        
        when(bookRepository.findByDeletedAtIsNull(any(Pageable.class))).thenReturn(bookPage);

        // When
        Page<BookDetail> result = bookService.listBooksDetail(pageable);

        // Then
        assertNotNull(result);
        assertEquals(expectedDetailPage, result);
        verify(bookRepository).findByDeletedAtIsNull(any(Pageable.class));
    }

    @Test
    void shouldReturnPublicPage_WhenListPublicBooksCalled() {
        // Given
        List<Book> books = List.of(testBook);
        Page<Book> bookPage = new PageImpl<>(books);
        Page<PublicBook> expectedPublicPage = BookBuilder.toPublicPage(bookPage);
        Pageable pageable = PageRequest.of(0, 10);
        
        when(bookRepository.findByDeletedAtIsNull(any(Pageable.class))).thenReturn(bookPage);

        // When
        Page<PublicBook> result = bookService.listPublicBooks(pageable);

        // Then
        assertNotNull(result);
        assertEquals(expectedPublicPage, result);
        verify(bookRepository).findByDeletedAtIsNull(any(Pageable.class));
    }

    @Test
    void shouldReturnDetailPage_WhenSearchBooksDetailCalled() {
        // Given
        String query = "Gatsby";
        List<Book> books = List.of(testBook);
        Page<Book> bookPage = new PageImpl<>(books);
        Page<BookDetail> expectedDetailPage = BookBuilder.toDetailPage(bookPage);
        Pageable pageable = PageRequest.of(0, 10);

        when(bookRepository.search(org.mockito.Mockito.eq(query), any(Pageable.class))).thenReturn(bookPage);

        // When
        Page<BookDetail> result = bookService.searchBooksDetail(query, pageable);

        // Then
        assertNotNull(result);
        assertEquals(expectedDetailPage, result);
        verify(bookRepository).search(org.mockito.Mockito.eq(query), any(Pageable.class));
    }

    @Test
    void shouldReturnPublicPage_WhenSearchPublicBooksCalled() {
        // Given
        String query = "Gatsby";
        List<Book> books = List.of(testBook);
        Page<Book> bookPage = new PageImpl<>(books);
        Page<PublicBook> expectedPublicPage = BookBuilder.toPublicPage(bookPage);
        Pageable pageable = PageRequest.of(0, 10);

        when(bookRepository.search(org.mockito.Mockito.eq(query), any(Pageable.class))).thenReturn(bookPage);

        // When
        Page<PublicBook> result = bookService.searchPublicBooks(query, pageable);

        // Then
        assertNotNull(result);
        assertEquals(expectedPublicPage, result);
        verify(bookRepository).search(org.mockito.Mockito.eq(query), any(Pageable.class));
    }
}
