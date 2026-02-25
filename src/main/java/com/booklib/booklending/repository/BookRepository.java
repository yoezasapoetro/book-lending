package com.booklib.booklending.repository;

import com.booklib.booklending.entity.Book;
import com.booklib.booklending.model.enumeration.BookStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {
    Optional<Book> findByIdAndDeletedAtIsNull(Long id);
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Book b WHERE b.id = :id AND b.deletedAt IS NULL")
    Optional<Book> findByIdAndDeletedAtIsNullWithLock(@Param("id") Long id);
    
    Page<Book> findByDeletedAtIsNull(Pageable pageable);
    
    Page<Book> findByStatusAndDeletedAtIsNull(BookStatus status, Pageable pageable);
    
    @Query("SELECT b FROM Book b WHERE b.deletedAt IS NULL AND " +
           "(LOWER(b.title) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(b.author) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(b.isbn) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Book> search(@Param("query") String query, Pageable pageable);
    
    boolean existsByIsbn(String isbn);
}
