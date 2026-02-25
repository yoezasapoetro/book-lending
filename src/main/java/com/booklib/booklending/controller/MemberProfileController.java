package com.booklib.booklending.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.booklib.booklending.model.enumeration.MemberStatus;
import com.booklib.booklending.model.response.MemberProfile;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;


@RestController
@RequestMapping("/member-profile")
@Tag(name = "Member Profiles", description = "Member profile endpoints")
@SecurityRequirement(name = "ApiKeyAuth")
@PreAuthorize("hasRole('MEMBER')")
public class MemberProfileController {

    @GetMapping()
    public ResponseEntity<MemberProfile> getMemberProfile() {
        return ResponseEntity.ok(new MemberProfile(1L, "John Doe", "john.doe@example.com", MemberStatus.SUSPENDED.name(), "2025-10-20"));
    }
    
}
