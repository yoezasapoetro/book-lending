package com.booklib.booklending.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "fine_logs")
public class FineLog {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;
    
    @Column(name = "days_late", nullable = false)
    private Integer daysLate;
    
    @Column(name = "suspension_days", nullable = false)
    private Integer suspensionDays;
    
    @Column(name = "applied_until", nullable = false)
    private OffsetDateTime appliedUntil;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
    
    public FineLog() {
    }
    
    public FineLog(Member member, Loan loan, Integer daysLate, Integer suspensionDays, OffsetDateTime appliedUntil) {
        this.member = member;
        this.loan = loan;
        this.daysLate = daysLate;
        this.suspensionDays = suspensionDays;
        this.appliedUntil = appliedUntil;
    }
    
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public Member getMember() {
        return member;
    }
    
    public void setMember(Member member) {
        this.member = member;
    }
    
    public Loan getLoan() {
        return loan;
    }
    
    public void setLoan(Loan loan) {
        this.loan = loan;
    }
    
    public Integer getDaysLate() {
        return daysLate;
    }
    
    public void setDaysLate(Integer daysLate) {
        this.daysLate = daysLate;
    }
    
    public Integer getSuspensionDays() {
        return suspensionDays;
    }
    
    public void setSuspensionDays(Integer suspensionDays) {
        this.suspensionDays = suspensionDays;
    }
    
    public OffsetDateTime getAppliedUntil() {
        return appliedUntil;
    }
    
    public void setAppliedUntil(OffsetDateTime appliedUntil) {
        this.appliedUntil = appliedUntil;
    }
    
    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
