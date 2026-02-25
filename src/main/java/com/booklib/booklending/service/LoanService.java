package com.booklib.booklending.service;

import java.time.OffsetDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.booklib.booklending.builder.LoanBuilder;
import com.booklib.booklending.config.BookLendingConfiguration;
import com.booklib.booklending.entity.Book;
import com.booklib.booklending.entity.Loan;
import com.booklib.booklending.entity.Member;
import com.booklib.booklending.exception.BusinessRuleException;
import com.booklib.booklending.exception.ResourceNotFoundException;
import com.booklib.booklending.model.enumeration.BookStatus;
import com.booklib.booklending.model.enumeration.MemberStatus;
import com.booklib.booklending.model.request.LoanCheckoutRequest;
import com.booklib.booklending.model.request.LoanUpdate;
import com.booklib.booklending.model.response.LoanDetail;
import com.booklib.booklending.model.response.LoanSummary;
import com.booklib.booklending.repository.LoanRepository;
import com.booklib.booklending.repository.MemberRepository;

import io.micrometer.core.instrument.MeterRegistry;

@Service
@Transactional
public class LoanService {
    
    @Autowired
    private LoanRepository loanRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private BookService bookService;
    @Autowired
    private BookLendingConfiguration config;
    @Autowired
    private MeterRegistry meterRegistry;
    
    public LoanDetail checkout(LoanCheckoutRequest request) {
        Member member = memberRepository.findByIdAndDeletedAtIsNull(request.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member", request.memberId()));
        
        if (!member.isActive()) {
            throw new BusinessRuleException("Member is not active or is suspended");
        }
        
        if (member.isPenalized()) {
            throw new BusinessRuleException("Member is currently penalized until " + member.getPenaltyUntil());
        }
        
        long activeLoans = loanRepository.countByMemberIdAndReturnedAtIsNull(request.memberId());
        if (activeLoans >= config.getMaxLoansPerMember()) {
            throw new BusinessRuleException("Member has reached maximum loans (" + config.getMaxLoansPerMember() + ")");
        }
        
        Book book = bookService.getBookEntityById(request.bookId());
        
        if (book.isDeleted()) {
            throw new BusinessRuleException("Book is not available");
        }
        
        if (!book.isAvailable()) {
            throw new BusinessRuleException("Book is not available for checkout");
        }
        
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        if (book.getAvailableCopies() == 0) {
            book.setStatus(BookStatus.BORROWED);
        }
        
        OffsetDateTime dueDate = OffsetDateTime.now().plusDays(config.getLoanPeriodDays());
        Loan loan = new Loan(book, member, dueDate);
        
        Loan savedLoan = loanRepository.save(loan);
        
        meterRegistry.counter("library_loans_total", "type", "checkout").increment();
        
        return LoanBuilder.toDetail(savedLoan);
    }
    
    public LoanDetail returnBook(Long loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", loanId));
        
        if (loan.isReturned()) {
            throw new BusinessRuleException("Book already returned");
        }
        
        loan.setReturnedAt(OffsetDateTime.now());
        
        Book book = loan.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        if (book.getStatus() == BookStatus.BORROWED) {
            book.setStatus(BookStatus.AVAILABLE);
        }
        
        if (loan.isOverdue()) {
            applyPenalty(loan);
        }
        
        Loan savedLoan = loanRepository.save(loan);
        
        meterRegistry.counter("library_loans_total", "type", "return").increment();
        
        return LoanBuilder.toDetail(savedLoan);
    }
    
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void applyPenalty(Loan loan) {
        OffsetDateTime now = OffsetDateTime.now();
        long daysLate = java.time.Duration.between(loan.getDueDate(), now).toDays();
        
        if (daysLate <= 0) {
            return;
        }
        
        int suspensionDays = (int) (daysLate * 3); // 3 days suspension per day late
        OffsetDateTime penaltyUntil = now.plusDays(suspensionDays);
        
        Member member = loan.getMember();
        member.setPenaltyUntil(penaltyUntil);
        member.setStatus(MemberStatus.SUSPENDED);
        
        meterRegistry.counter("library_fines_total").increment();
    }
    
    public LoanDetail renewLoan(Long loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", loanId));
        
        if (!loan.isActive()) {
            throw new BusinessRuleException("Loan is not active");
        }
        
        if (loan.getRenewalCount() >= config.getMaxRenewals()) {
            throw new BusinessRuleException("Maximum renewals reached");
        }
        
        if (loan.isOverdue()) {
            throw new BusinessRuleException("Cannot renew overdue loan");
        }
        
        loan.setDueDate(loan.getDueDate().plusDays(config.getRenewalPeriodDays()));
        loan.setRenewalCount(loan.getRenewalCount() + 1);
        
        Loan saved = loanRepository.save(loan);

        return LoanBuilder.toDetail(saved);
    }
    
    public LoanDetail updateLoan(Long id, LoanUpdate request) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", id));
        
        if (loan.isReturned()) {
            throw new BusinessRuleException("Loan already returned");
        }
        
        if (request.returnedAt() != null) {
            loan.setReturnedAt(request.returnedAt());
            Book book = loan.getBook();
            book.setAvailableCopies(book.getAvailableCopies() + 1);
            if (book.getStatus() == BookStatus.BORROWED) {
                book.setStatus(BookStatus.AVAILABLE);
            }
            
            if (loan.isOverdue()) {
                applyPenalty(loan);
            }
            
            meterRegistry.counter("library_loans_total", "type", "return").increment();
        }
        
        if (request.dueDate() != null) {
            loan.setDueDate(request.dueDate());
        }
        
        if (request.renewalCount() != null) {
            loan.setRenewalCount(request.renewalCount());
        }
        
        Loan savedLoan = loanRepository.save(loan);
        return LoanBuilder.toDetail(savedLoan);
    }
    
    @Transactional(readOnly = true)
    public LoanSummary getLoanSummary(Long id) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", id));
        return LoanBuilder.toSummary(loan);
    }
    
    @Transactional(readOnly = true)
    public LoanDetail getLoanDetail(Long id) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", id));
        return LoanBuilder.toDetail(loan);
    }
    
    @Transactional(readOnly = true)
    public Page<LoanSummary> listLoansSummary(Pageable pageable) {
        Page<Loan> loans = loanRepository.findAll(pageable);
        return LoanBuilder.toSummaryPage(loans);
    }
    
    @Transactional(readOnly = true)
    public Page<LoanDetail> listLoansDetail(Pageable pageable) {
        Page<Loan> loans = loanRepository.findAll(pageable);
        return LoanBuilder.toDetailPage(loans);
    }
}
