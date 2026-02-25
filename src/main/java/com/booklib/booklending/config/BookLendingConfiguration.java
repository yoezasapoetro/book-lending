package com.booklib.booklending.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "app")
public class BookLendingConfiguration {
    
    @Value("${app.rules.loan-period-days:14}")
    private int loanPeriodDays;
    @Value("${app.rules.max-loans-per-member:5}")
    private int maxLoansPerMember;
    @Value("${app.rules.renewal-period-days:7}")
    private int renewalPeriodDays;
    @Value("${app.rules.max-renewals:1}")
    private int maxRenewals;
    private Map<String, String> apiKeys;
    
    public int getLoanPeriodDays() {
        return loanPeriodDays;
    }
    public int getMaxLoansPerMember() {
        return maxLoansPerMember;
    }
    public int getRenewalPeriodDays() {
        return renewalPeriodDays;
    }
    public int getMaxRenewals() {
        return maxRenewals;
    }
    public java.util.Map<String, String> getApiKeys() {
        return apiKeys;
    }
    public void setApiKeys(java.util.Map<String, String> apiKeys) {
        this.apiKeys = apiKeys;
    }
}