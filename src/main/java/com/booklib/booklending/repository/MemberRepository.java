package com.booklib.booklending.repository;

import com.booklib.booklending.entity.Member;
import com.booklib.booklending.model.enumeration.MemberStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    
    Optional<Member> findByEmail(String email);
    
    Optional<Member> findByIdAndDeletedAtIsNull(Long id);
    
    Page<Member> findByDeletedAtIsNull(Pageable pageable);
    
    Page<Member> findByStatusAndDeletedAtIsNull(MemberStatus status, Pageable pageable);
    
    boolean existsByEmail(String email);
    
    @Query("SELECT m FROM Member m WHERE m.deletedAt IS NULL AND LOWER(m.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    Page<Member> findByNameContainingIgnoreCaseAndDeletedAtIsNull(@Param("name") String name, Pageable pageable);
}
