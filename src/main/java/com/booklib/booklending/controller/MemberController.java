package com.booklib.booklending.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.booklib.booklending.model.request.MemberCreate;
import com.booklib.booklending.model.request.MemberUpdate;
import com.booklib.booklending.model.response.MemberDetail;
import com.booklib.booklending.service.MemberService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/members")
@Tag(name = "Members", description = "Member management endpoints")
@SecurityRequirement(name = "ApiKeyAuth")
@PreAuthorize("hasRole('ADMIN')")
public class MemberController {
    
    @Autowired
    private MemberService memberService;
    
    @PostMapping
    @Operation(summary = "Register a new member")
    public ResponseEntity<MemberDetail> registerMember(@Valid @RequestBody MemberCreate request) {
        MemberDetail saved = memberService.createMember(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Get member by ID")
    public ResponseEntity<MemberDetail> getMember(@PathVariable Long id) {
        MemberDetail member = memberService.getMemberDetail(id);
        return ResponseEntity.ok(member);
    }
    
    @GetMapping
    @Operation(summary = "List all members with pagination")
    public ResponseEntity<Page<MemberDetail>> listMembers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String status) {
        
        Sort sort = sortDir.equalsIgnoreCase("desc") ? 
                Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<MemberDetail> members;
        // if (status != null && !status.isEmpty()) {
        //     members = memberService.listMembersByStatus(MemberStatus.valueOf(status), pageable);
        // } else {
            members = memberService.listMembersDetail(pageable);
        // }
        
        return ResponseEntity.ok(members);
    }
    
    @PutMapping("/{id}")
    @Operation(summary = "Update member")
    public ResponseEntity<MemberDetail> updateMember(@PathVariable Long id, @RequestBody MemberUpdate request) {
        MemberDetail updated = memberService.updateMember(id, request);
        return ResponseEntity.ok(updated);
    }
    
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete member (soft delete)")
    public ResponseEntity<Void> deleteMember(@PathVariable Long id) {
        memberService.deleteMember(id);
        return ResponseEntity.noContent().build();
    }
    
    @PatchMapping("/{id}/clear-penalty")
    @Operation(summary = "Clear member penalty")
    public ResponseEntity<MemberDetail> clearPenalty(@PathVariable Long id) {
        MemberDetail member = memberService.clearPenalty(id);
        return ResponseEntity.ok(member);
    }
}
