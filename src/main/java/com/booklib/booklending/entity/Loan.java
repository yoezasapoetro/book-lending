package com.booklib.booklending.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "loans")
public class Loan {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;
    
    @Column(name = "borrowed_at", nullable = false, updatable = false)
    private OffsetDateTime borrowedAt;
    
    @Column(name = "due_date", nullable = false)
    private OffsetDateTime dueDate;
    
    @Column(name = "returned_at")
    private OffsetDateTime returnedAt;
    
    @Column(name = "renewal_count", nullable = false)
    private Integer renewalCount = 0;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
    
    @Version
    private Integer version;
    
    public Loan() {
    }
    
    public Loan(Book book, Member member, OffsetDateTime dueDate) {
        this.book = book;
        this.member = member;
        this.borrowedAt = OffsetDateTime.now();
        this.dueDate = dueDate;
    }
    
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public Book getBook() {
        return book;
    }
    
    public void setBook(Book book) {
        this.book = book;
    }
    
    public Member getMember() {
        return member;
    }
    
    public void setMember(Member member) {
        this.member = member;
    }
    
    public OffsetDateTime getBorrowedAt() {
        return borrowedAt;
    }
    
    public void setBorrowedAt(OffsetDateTime borrowedAt) {
        this.borrowedAt = borrowedAt;
    }
    
    public OffsetDateTime getDueDate() {
        return dueDate;
    }
    
    public void setDueDate(OffsetDateTime dueDate) {
        this.dueDate = dueDate;
    }
    
    public OffsetDateTime getReturnedAt() {
        return returnedAt;
    }
    
    public void setReturnedAt(OffsetDateTime returnedAt) {
        this.returnedAt = returnedAt;
    }
    
    public Integer getRenewalCount() {
        return renewalCount;
    }
    
    public void setRenewalCount(Integer renewalCount) {
        this.renewalCount = renewalCount;
    }
    
    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    public Integer getVersion() {
        return version;
    }
    
    public void setVersion(Integer version) {
        this.version = version;
    }
    
    public boolean isActive() {
        return returnedAt == null;
    }
    
    public boolean isOverdue() {
        return isActive() && dueDate.isBefore(OffsetDateTime.now());
    }
    
    public boolean isReturned() {
        return returnedAt != null;
    }
}
