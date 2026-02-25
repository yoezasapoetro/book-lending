package com.booklib.booklending.service;

import java.lang.reflect.Field;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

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

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private LoanRepository loanRepository;

    private MemberService memberService;

    private Member testMember;
    private MemberCreate testMemberCreate;
    private MemberUpdate testMemberUpdate;

    @BeforeEach
    void setUp() throws Exception {
        memberService = new MemberService();
        
        // Use reflection to set private fields since no setters are available
        Field memberRepositoryField = MemberService.class.getDeclaredField("memberRepository");
        memberRepositoryField.setAccessible(true);
        memberRepositoryField.set(memberService, memberRepository);
        
        Field loanRepositoryField = MemberService.class.getDeclaredField("loanRepository");
        loanRepositoryField.setAccessible(true);
        loanRepositoryField.set(memberService, loanRepository);
        
        Field memberBuilderField = MemberService.class.getDeclaredField("memberBuilder");
        memberBuilderField.setAccessible(true);
        memberBuilderField.set(memberService, new MemberBuilder());

        testMember = new Member("John Doe", "john.doe@example.com");
        testMember.setId(1L);
        testMember.setStatus(MemberStatus.ACTIVE);
        testMember.setCreatedAt(OffsetDateTime.now());
        testMember.setUpdatedAt(OffsetDateTime.now());

        testMemberCreate = new MemberCreate("Jane Smith", "jane.smith@example.com");
        testMemberUpdate = new MemberUpdate("John Updated", "john.updated@example.com");
    }

    @Test
    void shouldCreateMember_WhenValidRequest() {
        // Given
        Member newMember = new Member("Jane Smith", "jane.smith@example.com");
        newMember.setStatus(MemberStatus.ACTIVE);
        newMember.setId(2L);
        newMember.setCreatedAt(OffsetDateTime.now());
        newMember.setUpdatedAt(OffsetDateTime.now());

        when(memberRepository.existsByEmail("jane.smith@example.com")).thenReturn(false);
        when(memberRepository.save(any(Member.class))).thenReturn(newMember);

        // When
        MemberDetail result = memberService.createMember(testMemberCreate);

        // Then
        assertNotNull(result);
        assertEquals("Jane Smith", result.name());
        assertEquals("jane.smith@example.com", result.email());
        assertEquals("ACTIVE", result.status());
        verify(memberRepository).existsByEmail("jane.smith@example.com");
        verify(memberRepository).save(any(Member.class));
    }

    @Test
    void shouldThrowBusinessRuleException_WhenCreatingMemberWithExistingEmail() {
        // Given
        when(memberRepository.existsByEmail("jane.smith@example.com")).thenReturn(true);

        // When & Then
        BusinessRuleException exception = assertThrows(
                BusinessRuleException.class,
                () -> memberService.createMember(testMemberCreate)
        );
        assertEquals("Member with email jane.smith@example.com already exists", exception.getMessage());
        verify(memberRepository).existsByEmail("jane.smith@example.com");
        verify(memberRepository, never()).save(any(Member.class));
    }

    @Test
    void shouldUpdateMemberName_WhenOnlyNameProvided() {
        // Given
        MemberUpdate nameOnlyUpdate = new MemberUpdate("John Updated", null);
        Member updatedMember = new Member("John Updated", "john.doe@example.com");
        updatedMember.setId(1L);
        updatedMember.setStatus(MemberStatus.ACTIVE);
        updatedMember.setCreatedAt(OffsetDateTime.now());
        updatedMember.setUpdatedAt(OffsetDateTime.now());

        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));
        when(memberRepository.save(any(Member.class))).thenReturn(updatedMember);

        // When
        MemberDetail result = memberService.updateMember(1L, nameOnlyUpdate);

        // Then
        assertNotNull(result);
        assertEquals("John Updated", result.name());
        assertEquals("john.doe@example.com", result.email());
        verify(memberRepository).findByIdAndDeletedAtIsNull(1L);
        verify(memberRepository).save(any(Member.class));
    }

    @Test
    void shouldUpdateMemberEmail_WhenEmailDifferentAndNotInUse() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));
        when(memberRepository.existsByEmail("john.updated@example.com")).thenReturn(false);
        
        Member updatedMember = new Member("John Doe", "john.updated@example.com");
        updatedMember.setId(1L);
        updatedMember.setStatus(MemberStatus.ACTIVE);
        updatedMember.setCreatedAt(OffsetDateTime.now());
        updatedMember.setUpdatedAt(OffsetDateTime.now());
        
        when(memberRepository.save(any(Member.class))).thenReturn(updatedMember);

        // When
        MemberDetail result = memberService.updateMember(1L, testMemberUpdate);

        // Then
        assertNotNull(result);
        assertEquals("john.updated@example.com", result.email());
        verify(memberRepository).findByIdAndDeletedAtIsNull(1L);
        verify(memberRepository).existsByEmail("john.updated@example.com");
        verify(memberRepository).save(any(Member.class));
    }

    @Test
    void shouldUpdateBothNameAndEmail_WhenBothProvided() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));
        when(memberRepository.existsByEmail("john.updated@example.com")).thenReturn(false);
        
        Member updatedMember = new Member("John Updated", "john.updated@example.com");
        updatedMember.setId(1L);
        updatedMember.setStatus(MemberStatus.ACTIVE);
        updatedMember.setCreatedAt(OffsetDateTime.now());
        updatedMember.setUpdatedAt(OffsetDateTime.now());
        
        when(memberRepository.save(any(Member.class))).thenReturn(updatedMember);

        // When
        MemberDetail result = memberService.updateMember(1L, testMemberUpdate);

        // Then
        assertNotNull(result);
        assertEquals("John Updated", result.name());
        assertEquals("john.updated@example.com", result.email());
        verify(memberRepository).findByIdAndDeletedAtIsNull(1L);
        verify(memberRepository).existsByEmail("john.updated@example.com");
        verify(memberRepository).save(any(Member.class));
    }

    @Test
    void shouldNotCheckEmailConflict_WhenUpdatingWithSameEmail() {
        // Given
        MemberUpdate sameEmailUpdate = new MemberUpdate("John Updated", "john.doe@example.com");
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));
        
        Member updatedMember = new Member("John Updated", "john.doe@example.com");
        updatedMember.setId(1L);
        updatedMember.setStatus(MemberStatus.ACTIVE);
        updatedMember.setCreatedAt(OffsetDateTime.now());
        updatedMember.setUpdatedAt(OffsetDateTime.now());
        
        when(memberRepository.save(any(Member.class))).thenReturn(updatedMember);

        // When
        MemberDetail result = memberService.updateMember(1L, sameEmailUpdate);

        // Then
        assertNotNull(result);
        assertEquals("John Updated", result.name());
        assertEquals("john.doe@example.com", result.email());
        verify(memberRepository).findByIdAndDeletedAtIsNull(1L);
        verify(memberRepository, never()).existsByEmail(any(String.class));
        verify(memberRepository).save(any(Member.class));
    }

    @Test
    void shouldThrowResourceNotFoundException_WhenUpdatingNonExistentMember() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(999L)).thenReturn(Optional.empty());

        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.updateMember(999L, testMemberUpdate)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
        verify(memberRepository).findByIdAndDeletedAtIsNull(999L);
        verify(memberRepository, never()).save(any(Member.class));
    }

    @Test
    void shouldThrowBusinessRuleException_WhenUpdatingWithExistingEmail() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));
        when(memberRepository.existsByEmail("john.updated@example.com")).thenReturn(true);

        // When & Then
        BusinessRuleException exception = assertThrows(
                BusinessRuleException.class,
                () -> memberService.updateMember(1L, testMemberUpdate)
        );
        assertEquals("Email john.updated@example.com is already in use", exception.getMessage());
        verify(memberRepository).findByIdAndDeletedAtIsNull(1L);
        verify(memberRepository).existsByEmail("john.updated@example.com");
        verify(memberRepository, never()).save(any(Member.class));
    }

    @Test
    void shouldReturnMemberDetail_WhenGettingExistingMember() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));

        // When
        MemberDetail result = memberService.getMemberDetail(1L);

        // Then
        assertNotNull(result);
        assertEquals("John Doe", result.name());
        assertEquals("john.doe@example.com", result.email());
        assertEquals("ACTIVE", result.status());
        verify(memberRepository).findByIdAndDeletedAtIsNull(1L);
    }

    @Test
    void shouldThrowResourceNotFoundException_WhenGettingNonExistentMember() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(999L)).thenReturn(Optional.empty());

        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.getMemberDetail(999L)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
        verify(memberRepository).findByIdAndDeletedAtIsNull(999L);
    }

    @Test
    void shouldReturnPagedMembers_WhenListingMembers() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Member> memberPage = new PageImpl<>(java.util.List.of(testMember));
        
        when(memberRepository.findByDeletedAtIsNull(pageable)).thenReturn(memberPage);

        // When
        Page<MemberDetail> result = memberService.listMembersDetail(pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals("John Doe", result.getContent().get(0).name());
        assertEquals("john.doe@example.com", result.getContent().get(0).email());
        verify(memberRepository).findByDeletedAtIsNull(pageable);
    }

    @Test
    void shouldReturnEmptyPage_WhenNoMembersExist() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Member> emptyPage = new PageImpl<>(java.util.Collections.emptyList());
        
        when(memberRepository.findByDeletedAtIsNull(pageable)).thenReturn(emptyPage);

        // When
        Page<MemberDetail> result = memberService.listMembersDetail(pageable);

        // Then
        assertNotNull(result);
        assertEquals(0, result.getTotalElements());
        assertTrue(result.getContent().isEmpty());
        verify(memberRepository).findByDeletedAtIsNull(pageable);
    }

    @Test
    void shouldSoftDeleteMember_WhenMemberHasNoActiveLoans() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));
        when(loanRepository.existsByMemberIdAndReturnedAtIsNull(1L)).thenReturn(false);
        when(memberRepository.save(any(Member.class))).thenReturn(testMember);

        // When
        memberService.deleteMember(1L);

        // Then
        verify(memberRepository).findByIdAndDeletedAtIsNull(1L);
        verify(loanRepository).existsByMemberIdAndReturnedAtIsNull(1L);
        verify(memberRepository).save(testMember);
        assertNotNull(testMember.getDeletedAt());
    }

    @Test
    void shouldThrowResourceNotFoundException_WhenDeletingNonExistentMember() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(999L)).thenReturn(Optional.empty());

        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.deleteMember(999L)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
        verify(memberRepository).findByIdAndDeletedAtIsNull(999L);
        verify(loanRepository, never()).existsByMemberIdAndReturnedAtIsNull(any(Long.class));
        verify(memberRepository, never()).save(any(Member.class));
    }

    @Test
    void shouldThrowBusinessRuleException_WhenDeletingMemberWithActiveLoans() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));
        when(loanRepository.existsByMemberIdAndReturnedAtIsNull(1L)).thenReturn(true);

        // When & Then
        BusinessRuleException exception = assertThrows(
                BusinessRuleException.class,
                () -> memberService.deleteMember(1L)
        );
        assertEquals("Cannot delete member with active loans", exception.getMessage());
        verify(memberRepository).findByIdAndDeletedAtIsNull(1L);
        verify(loanRepository).existsByMemberIdAndReturnedAtIsNull(1L);
        verify(memberRepository, never()).save(any(Member.class));
    }

    @Test
    void shouldClearPenalty_WhenMemberExists() {
        // Given
        Member penalizedMember = new Member("John Doe", "john.doe@example.com");
        penalizedMember.setId(1L);
        penalizedMember.setStatus(MemberStatus.SUSPENDED);
        penalizedMember.setPenaltyUntil(OffsetDateTime.now().plusDays(7));
        penalizedMember.setCreatedAt(OffsetDateTime.now());
        penalizedMember.setUpdatedAt(OffsetDateTime.now());

        Member clearedMember = new Member("John Doe", "john.doe@example.com");
        clearedMember.setId(1L);
        clearedMember.setStatus(MemberStatus.ACTIVE);
        clearedMember.setPenaltyUntil(null);
        clearedMember.setCreatedAt(OffsetDateTime.now());
        clearedMember.setUpdatedAt(OffsetDateTime.now());

        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(penalizedMember));
        when(memberRepository.save(any(Member.class))).thenReturn(clearedMember);

        // When
        MemberDetail result = memberService.clearPenalty(1L);

        // Then
        assertNotNull(result);
        assertEquals("ACTIVE", result.status());
        assertNull(result.penaltyUntil());
        verify(memberRepository).findByIdAndDeletedAtIsNull(1L);
        verify(memberRepository).save(penalizedMember);
    }

    @Test
    void shouldThrowResourceNotFoundException_WhenClearingPenaltyForNonExistentMember() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(999L)).thenReturn(Optional.empty());

        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.clearPenalty(999L)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
        verify(memberRepository).findByIdAndDeletedAtIsNull(999L);
        verify(memberRepository, never()).save(any(Member.class));
    }

    @Test
    void shouldReturnMemberEntity_WhenGettingExistingMemberById() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(testMember));

        // When
        Member result = memberService.getMemberEntityById(1L);

        // Then
        assertNotNull(result);
        assertEquals("John Doe", result.getName());
        assertEquals("john.doe@example.com", result.getEmail());
        verify(memberRepository).findByIdAndDeletedAtIsNull(1L);
    }

    @Test
    void shouldThrowResourceNotFoundException_WhenGettingNonExistentMemberEntity() {
        // Given
        when(memberRepository.findByIdAndDeletedAtIsNull(999L)).thenReturn(Optional.empty());

        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.getMemberEntityById(999L)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
        verify(memberRepository).findByIdAndDeletedAtIsNull(999L);
    }
}
