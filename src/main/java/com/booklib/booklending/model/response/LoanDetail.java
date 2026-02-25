package com.booklib.booklending.model.response;

import java.time.OffsetDateTime;

public record LoanDetail(
    Long id,
    Long bookId,
    Long memberId,
    OffsetDateTime loanedAt,
    OffsetDateTime dueDate,
    OffsetDateTime returnedAt,
    Integer renewalCount,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
