package com.booklib.booklending.model.response;

import java.time.OffsetDateTime;

public record MemberDetail(
    Long id,
    String name,
    String email,
    String status,
    String penaltyUntil,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
