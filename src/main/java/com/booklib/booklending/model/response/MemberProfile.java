package com.booklib.booklending.model.response;

public record MemberProfile(
    Long id,
    String name,
    String email,
    String status,
    String penaltyUntil
) {
}
