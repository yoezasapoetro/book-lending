package com.booklib.booklending.builder;

import java.time.OffsetDateTime;

import org.springframework.data.domain.Page;

import com.booklib.booklending.entity.Book;
import com.booklib.booklending.entity.Loan;
import com.booklib.booklending.entity.Member;
import com.booklib.booklending.model.request.LoanCheckoutRequest;
import com.booklib.booklending.model.response.LoanDetail;
import com.booklib.booklending.model.response.LoanSummary;

public class LoanBuilder {

    public static LoanSummary toSummary(Loan loan) {
        return new LoanSummary(
                loan.getId(),
                loan.getBook() != null ? loan.getBook().getId() : null,
                loan.getMember() != null ? loan.getMember().getId() : null,
                loan.getBorrowedAt(),
                loan.getReturnedAt(),
                loan.isActive() ? "ACTIVE" : "RETURNED"
        );
    }

    public static LoanDetail toDetail(Loan loan) {
        return new LoanDetail(
                loan.getId(),
                loan.getBook() != null ? loan.getBook().getId() : null,
                loan.getMember() != null ? loan.getMember().getId() : null,
                loan.getBorrowedAt(),
                loan.getDueDate(),
                loan.getReturnedAt(),
                loan.getRenewalCount(),
                loan.getCreatedAt(),
                loan.getUpdatedAt()
        );
    }

    public static Loan toEntity(LoanCheckoutRequest request, Book book, Member member) {
        Loan loan = new Loan(book, member, OffsetDateTime.now().plusDays(14));
        return loan;
    }

    public static Page<LoanSummary> toSummaryPage(Page<Loan> loans) {
        return loans.map(LoanBuilder::toSummary);
    }

    public static Page<LoanDetail> toDetailPage(Page<Loan> loans) {
        return loans.map(LoanBuilder::toDetail);
    }
}
