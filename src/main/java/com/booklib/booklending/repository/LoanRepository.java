package com.booklib.booklending.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.booklib.booklending.entity.Loan;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    
    List<Loan> findByMemberIdAndReturnedAtIsNull(Long memberId);
    
    List<Loan> findByBookIdAndReturnedAtIsNull(Long bookId);
    
    boolean existsByBookIdAndReturnedAtIsNull(Long bookId);
    
    boolean existsByMemberIdAndReturnedAtIsNull(Long memberId);
    
    long countByMemberIdAndReturnedAtIsNull(Long memberId);
    
    @Query("SELECT l FROM Loan l WHERE l.dueDate < :now AND l.returnedAt IS NULL")
    List<Loan> findOverdueLoans(@Param("now") OffsetDateTime now);
    
    @Query("SELECT l FROM Loan l JOIN FETCH l.book b JOIN FETCH l.member m WHERE l.id = :id")
    @Override
    Optional<Loan> findById(@Param("id") Long id);
    
    @Query("SELECT l FROM Loan l JOIN FETCH l.book b JOIN FETCH l.member m WHERE l.member.id = :memberId AND l.returnedAt IS NULL")
    List<Loan> findActiveLoansByMemberIdWithBookAndMember(@Param("memberId") Long memberId);
    
    Page<Loan> findByMemberId(Long memberId, Pageable pageable);
    
    Page<Loan> findByBookId(Long bookId, Pageable pageable);
    
    long countByReturnedAtIsNull();

    @Query("SELECT l FROM Loan l WHERE " +
           "(:memberId IS NULL OR l.member.id = :memberId) AND " +
           "(:bookId IS NULL OR l.book.id = :bookId) AND " +
           "(:activeOnly = false OR l.returnedAt IS NULL)")
    Page<Loan> findByFilters(
            @Param("memberId") Long memberId,
            @Param("bookId") Long bookId,
            @Param("activeOnly") boolean activeOnly,
            Pageable pageable);
}
