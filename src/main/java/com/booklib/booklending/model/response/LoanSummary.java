package com.booklib.booklending.model.response;

import java.time.OffsetDateTime;

public record LoanSummary(
    Long id,
    Long bookId,
    Long memberId,
    OffsetDateTime loanedAt,
    OffsetDateTime returnedAt,
    String status
) {
}
