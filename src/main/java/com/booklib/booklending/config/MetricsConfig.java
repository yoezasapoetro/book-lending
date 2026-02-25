package com.booklib.booklending.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.booklib.booklending.repository.BookRepository;
import com.booklib.booklending.repository.LoanRepository;
import com.booklib.booklending.repository.MemberRepository;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;

@Component
public class MetricsConfig {

    @Autowired
    private MeterRegistry meterRegistry;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private LoanRepository loanRepository;

    @PostConstruct
    public void init() {
        meterRegistry.gauge("library_books_total", bookRepository, BookRepository::count);
        meterRegistry.gauge("library_members_total", memberRepository, MemberRepository::count);
        meterRegistry.gauge("library_loans_total", loanRepository, LoanRepository::count);
    }
}
