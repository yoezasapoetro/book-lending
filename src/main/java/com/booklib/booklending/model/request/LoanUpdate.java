package com.booklib.booklending.model.request;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotNull;

public record LoanUpdate(
    @NotNull(message = "Loan ID is required") Long id,
    OffsetDateTime returnedAt,
    Integer renewalCount,
    OffsetDateTime dueDate
) {
}
