package com.booklib.booklending.model.response;

import java.time.OffsetDateTime;

import com.booklib.booklending.model.enumeration.BookStatus;

public record PublicBook(
    Long id,
    String title,
    String author,
    String isbn,
    Integer publicationYear,
    Integer totalCopies,
    Integer availableCopies,
    BookStatus status,
    OffsetDateTime updatedAt
) {
}
