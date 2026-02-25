package com.booklib.booklending.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.booklib.booklending.model.request.LoanCheckoutRequest;
import com.booklib.booklending.model.request.LoanUpdate;
import com.booklib.booklending.model.response.LoanDetail;
import com.booklib.booklending.model.response.LoanSummary;
import com.booklib.booklending.service.LoanService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/loans")
@Tag(name = "Loans", description = "Loan management endpoints")
@SecurityRequirement(name = "ApiKeyAuth")
public class LoanController {
    
    @Autowired
    private LoanService loanService;
    
    @PostMapping
    @Operation(summary = "Checkout a book")
    public ResponseEntity<LoanDetail> checkoutBook(@Valid @RequestBody LoanCheckoutRequest request) {
        LoanDetail loan = loanService.checkout(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(loan);
    }
    
    @PatchMapping("/{id}/return")
    @Operation(summary = "Return a book")
    public ResponseEntity<LoanDetail> returnBook(@PathVariable Long id) {
        LoanDetail loan = loanService.returnBook(id);
        return ResponseEntity.ok(loan);
    }
    
    @PatchMapping("/{id}/renewal")
    @Operation(summary = "Renew a book loan")
    public ResponseEntity<LoanDetail> renewBook(@PathVariable Long id) {
        LoanDetail loan = loanService.renewLoan(id);
        return ResponseEntity.ok(loan);
    }
    
    @PatchMapping("/{id}")
    @Operation(summary = "Update loan using request model")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LoanDetail> updateLoan(@PathVariable Long id, @Valid @RequestBody LoanUpdate request) {
        LoanDetail loan = loanService.updateLoan(id, request);
        return ResponseEntity.ok(loan);
    }
    
    @GetMapping("/{id}/summary")
    @Operation(summary = "Get loan summary by ID")
    @PreAuthorize("hasRole('MEMBER')")
    public ResponseEntity<LoanSummary> getLoanSummary(@PathVariable Long id) {
        LoanSummary loan = loanService.getLoanSummary(id);
        return ResponseEntity.ok(loan);
    }
    
    @GetMapping("/{id}/detail")
    @Operation(summary = "Get loan detail by ID (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LoanDetail> getLoanDetail(@PathVariable Long id) {
        LoanDetail loan = loanService.getLoanDetail(id);
        return ResponseEntity.ok(loan);
    }
    
    @GetMapping
    @Operation(summary = "List loans (Admin only)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<LoanDetail>> listLoans(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "borrowedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false) Long memberId,
            @RequestParam(required = false) Long bookId,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        
        Sort sort = sortDir.equalsIgnoreCase("desc") ? 
                Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<LoanDetail> loans = loanService.listLoansDetail(pageable);
        return ResponseEntity.ok(loans);
    }
}
