package com.booklib.booklending.config;

import com.booklib.booklending.repository.BookRepository;
import com.booklib.booklending.repository.LoanRepository;
import com.booklib.booklending.repository.MemberRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@Endpoint(id = "library")
public class LibraryHealthIndicator {
    
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private LoanRepository loanRepository;
    
    @ReadOperation
    public Map<String, Object> library() {
        try {
            long bookCount = bookRepository.count();
            long memberCount = memberRepository.count();
            long activeLoanCount = loanRepository.countByReturnedAtIsNull();
            
            Map<String, Object> result = new HashMap<>();
            result.put("status", "UP");
            result.put("books", bookCount);
            result.put("members", memberCount);
            result.put("activeLoans", activeLoanCount);
            return result;
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("status", "DOWN");
            result.put("error", e.getMessage());
            return result;
        }
    }
}
