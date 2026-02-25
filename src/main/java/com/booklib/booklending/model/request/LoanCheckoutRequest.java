package com.booklib.booklending.model.request;

import jakarta.validation.constraints.NotNull;

public record LoanCheckoutRequest(
    @NotNull(message = "Book ID is required") Long bookId,
    @NotNull(message = "Member ID is required") Long memberId
) {
}
