package com.booklib.booklending.model.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookCreate(
    
    @NotBlank(message = "Title is required")
    String title,
    
    @NotBlank(message = "Author is required")
    String author,
    
    @NotBlank(message = "ISBN is required")
    @Size(max = 20, message = "ISBN must be at most 20 characters")
    String isbn,
    
    @NotNull(message = "Publication year is required")
    Integer publicationYear,
    
    @Min(value = 1, message = "Total copies must be at least 1")
    Integer totalCopies
) {
}
