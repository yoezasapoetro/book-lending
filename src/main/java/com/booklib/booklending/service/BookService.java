package com.booklib.booklending.service;

import java.time.OffsetDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

@Service
@Transactional
public class BookService {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private LoanRepository loanRepository;

    public void setBookRepository(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public void setLoanRepository(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    @Transactional(readOnly = true)
    public Page<Book> listBooks(Pageable pageable) {
        return bookRepository.findByDeletedAtIsNull(pageable);
    }
    
    @Transactional(readOnly = true)
    public Page<Book> searchBooks(String query, Pageable pageable) {
        if (query == null || query.isEmpty()) {
            return listBooks(pageable);
        }
        return bookRepository.search(query, pageable);
    }
    
    @Transactional(readOnly = true)
    public Page<Book> listBooksByStatus(BookStatus status, Pageable pageable) {
        return bookRepository.findByStatusAndDeletedAtIsNull(status, pageable);
    }

    public void deleteBook(Long id) {
        Book book = getBookEntityById(id);
        
        if (loanRepository.existsByBookIdAndReturnedAtIsNull(id)) {
            throw new BusinessRuleException("Cannot delete book with active loans");
        }
        
        book.setDeletedAt(OffsetDateTime.now());
        bookRepository.save(book);
    }
    
    @Transactional(readOnly = true)
    public Book getBookEntityById(Long id) {
        return bookRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book", id));
    }
    // New methods using request/response models
    
    public BookDetail createBook(BookCreate bookCreate) {
        if (bookRepository.existsByIsbn(bookCreate.isbn())) {
            throw new BusinessRuleException("Book with ISBN " + bookCreate.isbn() + " already exists");
        }
        Book book = BookBuilder.toEntity(bookCreate);
        Book savedBook = bookRepository.save(book);
        return BookBuilder.toDetail(savedBook);
    }
    
    public BookDetail updateBook(Long id, BookUpdate bookUpdate) {
        Book book = getBookEntityById(id);
        
        if (bookUpdate.isbn() != null && !bookUpdate.isbn().equals(book.getIsbn())) {
            if (bookRepository.existsByIsbn(bookUpdate.isbn())) {
                throw new BusinessRuleException("Book with ISBN " + bookUpdate.isbn() + " already exists");
            }
        }
        
        Book updatedBook = BookBuilder.toEntity(bookUpdate, book);
        
        if (updatedBook.getAvailableCopies() < 0) {
            throw new BusinessRuleException("Cannot reduce total copies below borrowed count");
        }
        
        if (updatedBook.getAvailableCopies() > updatedBook.getTotalCopies()) {
            throw new BusinessRuleException("Available copies cannot exceed total copies");
        }
        
        Book savedBook = bookRepository.save(updatedBook);
        return BookBuilder.toDetail(savedBook);
    }

    @Transactional(readOnly = true)
    public BookDetail getBookDetail(Long id) {
        Book book = getBookEntityById(id);
        return BookBuilder.toDetail(book);
    }
    
    @Transactional(readOnly = true)
    public PublicBook getPublicBook(Long id) {
        Book book = getBookEntityById(id);
        return BookBuilder.toPublic(book);
    }
    
    @Transactional(readOnly = true)
    public Page<BookDetail> listBooksDetail(Pageable pageable) {
        Page<Book> books = bookRepository.findByDeletedAtIsNull(pageable);
        return BookBuilder.toDetailPage(books);
    }
    
    @Transactional(readOnly = true)
    public Page<PublicBook> listPublicBooks(Pageable pageable) {
        Page<Book> books = bookRepository.findByDeletedAtIsNull(pageable);
        return BookBuilder.toPublicPage(books);
    }
    
    @Transactional(readOnly = true)
    public Page<BookDetail> searchBooksDetail(String query, Pageable pageable) {
        Page<Book> books;
        if (query == null || query.isEmpty()) {
            books = bookRepository.findByDeletedAtIsNull(pageable);
        } else {
            books = bookRepository.search(query, pageable);
        }
        return BookBuilder.toDetailPage(books);
    }
    
    public Page<PublicBook> searchPublicBooks(String query, Pageable pageable) {
        Page<Book> books;
        if (query == null || query.isEmpty()) {
            books = bookRepository.findByDeletedAtIsNull(pageable);
        } else {
            books = bookRepository.search(query, pageable);
        }
        return BookBuilder.toPublicPage(books);
    }
}
