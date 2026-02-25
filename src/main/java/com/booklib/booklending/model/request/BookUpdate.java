package com.booklib.booklending.model.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record BookUpdate(
    
    @Size(max = 255, message = "Title must be at most 255 characters")
    String title,
    
    @Size(max = 255, message = "Author must be at most 255 characters")
    String author,
    
    @Size(max = 20, message = "ISBN must be at most 20 characters")
    String isbn,
    
    Integer publicationYear,
    
    @Min(value = 1, message = "Total copies must be at least 1")
    Integer totalCopies
) {
}
