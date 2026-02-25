package com.booklib.booklending.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.booklib.booklending.model.response.PublicBook;
import com.booklib.booklending.service.BookService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/public/books")
@Tag(name = "Public Books", description = "Public book endpoints")
public class PublicBookController {

    @Autowired
    private BookService bookService;

    @GetMapping("/{id}")
    @Operation(summary = "Get public book by ID")
    public ResponseEntity<PublicBook> getPublicBook(@PathVariable Long id) {
        PublicBook book = bookService.getPublicBook(id);
        return ResponseEntity.ok(book);
    }
    
    @GetMapping
    @Operation(summary = "List all public books")
    public ResponseEntity<Page<PublicBook>> listPublicBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String query) {
        
        // Sanitize page and size parameters to prevent negative values
        page = Math.max(0, page);
        size = Math.max(1, Math.min(size, 100)); // Min 1, max 100 to prevent excessive results
        
        Sort sort = sortDir.equalsIgnoreCase("desc") ? 
                Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<PublicBook> books;

        if (query != null && !query.isEmpty()) {
            books = bookService.searchPublicBooks(query, pageable);
        } else {
            books = bookService.listPublicBooks(pageable);
        }
        
        return ResponseEntity.ok(books);
    }
}
