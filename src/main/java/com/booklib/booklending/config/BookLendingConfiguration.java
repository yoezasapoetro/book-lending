package com.booklib.booklending.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BookLendingConfiguration {
    
    @Value("${app.rules.loan-period-days:14}")
    private int loanPeriodDays;
    @Value("${app.rules.max-loans-per-member:5}")
    private int maxLoansPerMember;
    @Value("${app.rules.late-fine-days:3}")
    private int lateFineDays;
    @Value("${app.rules.renewal-period-days:7}")
    private int renewalPeriodDays;
    @Value("${app.rules.max-renewals:1}")
    private int maxRenewals;
    // @Value("${idempotency-key-ttl-hours:24}")
    // private int idempotencyKeyTtlHours;
    // @Value("${api-keys:}")
    // private Map<String, String> apiKeys;
    
    public int getLoanPeriodDays() {
        return loanPeriodDays;
    }
    
    public void setLoanPeriodDays(int loanPeriodDays) {
        this.loanPeriodDays = loanPeriodDays;
    }
    
    public int getMaxLoansPerMember() {
        return maxLoansPerMember;
    }
    
    public void setMaxLoansPerMember(int maxLoansPerMember) {
        this.maxLoansPerMember = maxLoansPerMember;
    }
    
    public int getLateFineDays() {
        return lateFineDays;
    }
    
    public void setLateFineDays(int lateFineDays) {
        this.lateFineDays = lateFineDays;
    }
    
    public int getRenewalPeriodDays() {
        return renewalPeriodDays;
    }
    
    public void setRenewalPeriodDays(int renewalPeriodDays) {
        this.renewalPeriodDays = renewalPeriodDays;
    }
    
    public int getMaxRenewals() {
        return maxRenewals;
    }
    
    public void setMaxRenewals(int maxRenewals) {
        this.maxRenewals = maxRenewals;
    }
    
    // public int getIdempotencyKeyTtlHours() {
    //     return idempotencyKeyTtlHours;
    // }
    
    // public void setIdempotencyKeyTtlHours(int idempotencyKeyTtlHours) {
    //     this.idempotencyKeyTtlHours = idempotencyKeyTtlHours;
    // }
}