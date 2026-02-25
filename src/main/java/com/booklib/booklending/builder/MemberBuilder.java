package com.booklib.booklending.builder;

import org.springframework.stereotype.Service;

import com.booklib.booklending.entity.Member;
import com.booklib.booklending.model.request.MemberCreate;
import com.booklib.booklending.model.request.MemberUpdate;
import com.booklib.booklending.model.response.MemberDetail;
import com.booklib.booklending.model.response.MemberProfile;

@Service
public class MemberBuilder {

    public Member toEntity(MemberCreate request) {
        return new Member(request.name(), request.email());
    }

    public Member toEntity(MemberUpdate request) {
        Member member = new Member();
        member.setName(request.name());
        member.setEmail(request.email());
        return member;
    }

    public MemberDetail toDetail(Member member) {
        return new MemberDetail(
                member.getId(),
                member.getName(),
                member.getEmail(),
                member.getStatus() != null ? member.getStatus().name() : null,
                member.getPenaltyUntil() != null ? member.getPenaltyUntil().toString() : null,
                member.getCreatedAt(),
                member.getUpdatedAt()
        );
    }

    public MemberProfile toProfile(Member member) {
        return new MemberProfile(
                member.getId(),
                member.getName(),
                member.getEmail(),
                member.getStatus() != null ? member.getStatus().name() : null,
                member.getPenaltyUntil() != null ? member.getPenaltyUntil().toString() : null
        );
    }
}
