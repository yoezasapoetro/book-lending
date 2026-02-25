package com.booklib.booklending.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.booklib.booklending.model.request.BookCreate;
import com.booklib.booklending.model.response.BookDetail;
import com.booklib.booklending.model.request.BookUpdate;
import com.booklib.booklending.service.BookService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/books")
@Tag(name = "Books", description = "Book management endpoints")
@SecurityRequirement(name = "ApiKeyAuth")
@PreAuthorize("hasRole('ADMIN')")
public class BookController {

    @Autowired
    private BookService bookService;

    @GetMapping
    @Operation(summary = "List all books with pagination")
    public ResponseEntity<Page<BookDetail>> listBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "title") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String status) {
        
        Sort sort = sortDir.equalsIgnoreCase("desc") ? 
                Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<BookDetail> books;
        if (query != null && !query.isEmpty()) {
            books = bookService.searchBooksDetail(query, pageable);
        } else {
            books = bookService.listBooksDetail(pageable);
        }
        
        return ResponseEntity.ok(books);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete book (soft delete)")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }
    
    // CRUD endpoints using request/response models
    
    @PostMapping()
    @Operation(summary = "Create a new book using request model")
    public ResponseEntity<BookDetail> createBook(@Valid @RequestBody BookCreate bookCreate) {
        BookDetail book = bookService.createBook(bookCreate);
        return ResponseEntity.status(HttpStatus.CREATED).body(book);
    }
    
    @PutMapping("/{id}")
    @Operation(summary = "Update book using request model")
    public ResponseEntity<BookDetail> updateBookWithModel(@PathVariable Long id, @Valid @RequestBody BookUpdate bookUpdate) {
        BookDetail book = bookService.updateBook(id, bookUpdate);
        return ResponseEntity.ok(book);
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Get book detail by ID (Admin only)")
    public ResponseEntity<BookDetail> getBookDetail(@PathVariable Long id) {
        BookDetail book = bookService.getBookDetail(id);
        return ResponseEntity.ok(book);
    }
}
