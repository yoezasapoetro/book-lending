package com.booklib.booklending.service;

import java.time.OffsetDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.booklib.booklending.builder.MemberBuilder;
import com.booklib.booklending.entity.Member;
import com.booklib.booklending.exception.BusinessRuleException;
import com.booklib.booklending.exception.ResourceNotFoundException;
import com.booklib.booklending.model.enumeration.MemberStatus;
import com.booklib.booklending.model.request.MemberCreate;
import com.booklib.booklending.model.request.MemberUpdate;
import com.booklib.booklending.model.response.MemberDetail;
import com.booklib.booklending.repository.LoanRepository;
import com.booklib.booklending.repository.MemberRepository;

@Service
@Transactional
public class MemberService {
    
    @Autowired
    private MemberRepository memberRepository;
    
    @Autowired
    private LoanRepository loanRepository;
    
    @Autowired
    private MemberBuilder memberBuilder;
    
    public void deleteMember(Long id) {
        Member member = getMemberEntityById(id);
        
        if (loanRepository.existsByMemberIdAndReturnedAtIsNull(id)) {
            throw new BusinessRuleException("Cannot delete member with active loans");
        }
        
        member.setDeletedAt(OffsetDateTime.now());
        memberRepository.save(member);
    }
    
    @Transactional
    public MemberDetail clearPenalty(Long id) {
        Member member = getMemberEntityById(id);
        // penalty still under discussed
        member.setPenaltyUntil(null);
        member.setStatus(MemberStatus.ACTIVE);
        Member saved = memberRepository.save(member);
        return memberBuilder.toDetail(saved);
    }
    
    @Transactional(readOnly = true)
    public Member getMemberEntityById(Long id) {
        return memberRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Member", id));
    }

    public MemberDetail createMember(MemberCreate request) {
        Member member = memberBuilder.toEntity(request);
        if (memberRepository.existsByEmail(member.getEmail())) {
            throw new BusinessRuleException("Member with email " + member.getEmail() + " already exists");
        }
        member.setStatus(MemberStatus.ACTIVE);
        Member saved = memberRepository.save(member);
        return memberBuilder.toDetail(saved);
    }
    
    public MemberDetail updateMember(Long id, MemberUpdate request) {
        Member member = getMemberEntityById(id);
        
        if (request.name() != null) {
            member.setName(request.name());
        }
        if (request.email() != null && !request.email().equals(member.getEmail())) {
            if (memberRepository.existsByEmail(request.email())) {
                throw new BusinessRuleException("Email " + request.email() + " is already in use");
            }
            member.setEmail(request.email());
        }
        
        Member saved = memberRepository.save(member);
        return memberBuilder.toDetail(saved);
    }
    
    public MemberDetail getMemberDetail(Long id) {
        Member member = getMemberEntityById(id);
        return memberBuilder.toDetail(member);
    }
    
    public Page<MemberDetail> listMembersDetail(Pageable pageable) {
        Page<Member> members = memberRepository.findByDeletedAtIsNull(pageable);
        return members.map(memberBuilder::toDetail);
    }
}
