package com.booklib.booklending.model.response;

import com.booklib.booklending.model.enumeration.BookStatus;
import java.time.OffsetDateTime;

public record BookDetail(
    Long id,
    String title,
    String author,
    String isbn,
    Integer publicationYear,
    Integer totalCopies,
    Integer availableCopies,
    BookStatus status,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
