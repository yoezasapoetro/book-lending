package com.booklib.booklending.service;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.booklib.booklending.entity.Book;
import com.booklib.booklending.entity.Loan;
import com.booklib.booklending.entity.Member;
import com.booklib.booklending.exception.BusinessRuleException;
import com.booklib.booklending.exception.ResourceNotFoundException;
import com.booklib.booklending.model.enumeration.BookStatus;
import com.booklib.booklending.model.enumeration.MemberStatus;
import com.booklib.booklending.model.request.MemberCreate;
import com.booklib.booklending.model.request.MemberUpdate;
import com.booklib.booklending.model.response.MemberDetail;
import com.booklib.booklending.repository.BookRepository;
import com.booklib.booklending.repository.LoanRepository;
import com.booklib.booklending.repository.MemberRepository;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
@Transactional
class MemberServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(org.springframework.test.context.DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @Autowired
    private MemberService memberService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Test
    void shouldCreateMember_WhenValidRequest() {
        // Given
        MemberCreate request = new MemberCreate("John Doe", "john.doe@example.com");

        // When
        MemberDetail result = memberService.createMember(request);

        // Then
        assertNotNull(result);
        assertEquals("John Doe", result.name());
        assertEquals("john.doe@example.com", result.email());
        assertEquals("ACTIVE", result.status());
        assertNull(result.penaltyUntil());
        assertNotNull(result.createdAt());
        assertNotNull(result.updatedAt());

        // Verify database state
        Member savedMember = memberRepository.findById(result.id()).orElse(null);
        assertNotNull(savedMember);
        assertEquals("John Doe", savedMember.getName());
        assertEquals("john.doe@example.com", savedMember.getEmail());
        assertEquals(MemberStatus.ACTIVE, savedMember.getStatus());
    }

    @Test
    void shouldThrowBusinessRuleException_WhenCreatingMemberWithExistingEmail() {
        // Given
        MemberCreate request1 = new MemberCreate("John Doe", "john.doe@example.com");
        MemberCreate request2 = new MemberCreate("Jane Smith", "john.doe@example.com");
        
        memberService.createMember(request1);

        // When & Then
        BusinessRuleException exception = assertThrows(
                BusinessRuleException.class,
                () -> memberService.createMember(request2)
        );
        assertEquals("Member with email john.doe@example.com already exists", exception.getMessage());
    }

    @Test
    void shouldUpdateMemberName_WhenOnlyNameProvided() {
        // Given
        MemberCreate createRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail created = memberService.createMember(createRequest);
        MemberUpdate updateRequest = new MemberUpdate("John Updated", null);

        // When
        MemberDetail result = memberService.updateMember(created.id(), updateRequest);

        // Then
        assertNotNull(result);
        assertEquals("John Updated", result.name());
        assertEquals("john.doe@example.com", result.email());
        // Note: updatedAt might be the same due to transaction timing, so we don't assert time difference

        // Verify database state
        Member updatedMember = memberRepository.findById(result.id()).orElse(null);
        assertNotNull(updatedMember);
        assertEquals("John Updated", updatedMember.getName());
        assertEquals("john.doe@example.com", updatedMember.getEmail());
    }

    @Test
    void shouldUpdateMemberEmail_WhenEmailDifferentAndNotInUse() {
        // Given
        MemberCreate createRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail created = memberService.createMember(createRequest);
        MemberUpdate updateRequest = new MemberUpdate(null, "john.updated@example.com");

        // When
        MemberDetail result = memberService.updateMember(created.id(), updateRequest);

        // Then
        assertNotNull(result);
        assertEquals("John Doe", result.name());
        assertEquals("john.updated@example.com", result.email());

        // Verify database state
        Member updatedMember = memberRepository.findById(result.id()).orElse(null);
        assertNotNull(updatedMember);
        assertEquals("John Doe", updatedMember.getName());
        assertEquals("john.updated@example.com", updatedMember.getEmail());
    }

    @Test
    void shouldUpdateBothNameAndEmail_WhenBothProvided() {
        // Given
        MemberCreate createRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail created = memberService.createMember(createRequest);
        MemberUpdate updateRequest = new MemberUpdate("John Updated", "john.updated@example.com");

        // When
        MemberDetail result = memberService.updateMember(created.id(), updateRequest);

        // Then
        assertNotNull(result);
        assertEquals("John Updated", result.name());
        assertEquals("john.updated@example.com", result.email());

        // Verify database state
        Member updatedMember = memberRepository.findById(result.id()).orElse(null);
        assertNotNull(updatedMember);
        assertEquals("John Updated", updatedMember.getName());
        assertEquals("john.updated@example.com", updatedMember.getEmail());
    }

    @Test
    void shouldNotUpdateEmail_WhenSameEmailProvided() {
        // Given
        MemberCreate createRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail created = memberService.createMember(createRequest);
        MemberUpdate updateRequest = new MemberUpdate("John Updated", "john.doe@example.com");

        // When
        MemberDetail result = memberService.updateMember(created.id(), updateRequest);

        // Then
        assertNotNull(result);
        assertEquals("John Updated", result.name());
        assertEquals("john.doe@example.com", result.email());
    }

    @Test
    void shouldThrowResourceNotFoundException_WhenUpdatingNonExistentMember() {
        // Given
        MemberUpdate updateRequest = new MemberUpdate("John Updated", "john.updated@example.com");

        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.updateMember(999L, updateRequest)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
    }

    @Test
    void shouldThrowBusinessRuleException_WhenUpdatingWithExistingEmail() {
        // Given
        MemberCreate request1 = new MemberCreate("John Doe", "john.doe@example.com");
        MemberCreate request2 = new MemberCreate("Jane Smith", "jane.smith@example.com");
        MemberDetail member1 = memberService.createMember(request1);
        MemberDetail member2 = memberService.createMember(request2);
        
        MemberUpdate updateRequest = new MemberUpdate("John Updated", "jane.smith@example.com");

        // When & Then
        BusinessRuleException exception = assertThrows(
                BusinessRuleException.class,
                () -> memberService.updateMember(member1.id(), updateRequest)
        );
        assertEquals("Email jane.smith@example.com is already in use", exception.getMessage());
    }

    @Test
    void shouldReturnMemberDetail_WhenGettingExistingMember() {
        // Given
        MemberCreate createRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail created = memberService.createMember(createRequest);

        // When
        MemberDetail result = memberService.getMemberDetail(created.id());

        // Then
        assertNotNull(result);
        assertEquals(created.id(), result.id());
        assertEquals("John Doe", result.name());
        assertEquals("john.doe@example.com", result.email());
        assertEquals("ACTIVE", result.status());
    }

    @Test
    void shouldThrowResourceNotFoundException_WhenGettingNonExistentMember() {
        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.getMemberDetail(999L)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
    }

    @Test
    void shouldReturnPagedMembers_WhenListingMembers() {
        // Given
        MemberCreate request1 = new MemberCreate("John Doe", "john.doe@example.com");
        MemberCreate request2 = new MemberCreate("Jane Smith", "jane.smith@example.com");
        MemberCreate request3 = new MemberCreate("Bob Johnson", "bob.johnson@example.com");
        
        memberService.createMember(request1);
        memberService.createMember(request2);
        memberService.createMember(request3);

        Pageable pageable = PageRequest.of(0, 10, Sort.by("name").ascending());

        // When
        Page<MemberDetail> result = memberService.listMembersDetail(pageable);

        // Then
        assertNotNull(result);
        assertEquals(3, result.getTotalElements());
        assertEquals(3, result.getContent().size());
        
        // Verify sorting
        List<MemberDetail> members = result.getContent();
        assertEquals("Bob Johnson", members.get(0).name());
        assertEquals("Jane Smith", members.get(1).name());
        assertEquals("John Doe", members.get(2).name());
    }

    @Test
    void shouldReturnEmptyPage_WhenNoMembersExist() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);

        // When
        Page<MemberDetail> result = memberService.listMembersDetail(pageable);

        // Then
        assertNotNull(result);
        assertEquals(0, result.getTotalElements());
        assertTrue(result.getContent().isEmpty());
    }

    @Test
    void shouldReturnPagedMembersWithPagination_WhenUsingDifferentPageSizes() {
        // Given
        for (int i = 1; i <= 5; i++) {
            MemberCreate request = new MemberCreate("Member " + i, "member" + i + "@example.com");
            memberService.createMember(request);
        }

        // When - First page with 2 items
        Pageable firstPage = PageRequest.of(0, 2, Sort.by("name").ascending());
        Page<MemberDetail> firstResult = memberService.listMembersDetail(firstPage);

        // Then
        assertEquals(5, firstResult.getTotalElements());
        assertEquals(2, firstResult.getContent().size());
        assertEquals("Member 1", firstResult.getContent().get(0).name());
        assertEquals("Member 2", firstResult.getContent().get(1).name());

        // When - Second page with 2 items
        Pageable secondPage = PageRequest.of(1, 2, Sort.by("name").ascending());
        Page<MemberDetail> secondResult = memberService.listMembersDetail(secondPage);

        // Then
        assertEquals(5, secondResult.getTotalElements());
        assertEquals(2, secondResult.getContent().size());
        assertEquals("Member 3", secondResult.getContent().get(0).name());
        assertEquals("Member 4", secondResult.getContent().get(1).name());

        // When - Third page with 1 item
        Pageable thirdPage = PageRequest.of(2, 2, Sort.by("name").ascending());
        Page<MemberDetail> thirdResult = memberService.listMembersDetail(thirdPage);

        // Then
        assertEquals(5, thirdResult.getTotalElements());
        assertEquals(1, thirdResult.getContent().size());
        assertEquals("Member 5", thirdResult.getContent().get(0).name());
    }

    @Test
    void shouldSoftDeleteMember_WhenMemberHasNoActiveLoans() {
        // Given
        MemberCreate createRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail created = memberService.createMember(createRequest);

        // When
        memberService.deleteMember(created.id());

        // Then
        // Member should not appear in listings
        Pageable pageable = PageRequest.of(0, 10);
        Page<MemberDetail> result = memberService.listMembersDetail(pageable);
        assertEquals(0, result.getTotalElements());

        // But member should still exist in database with deletedAt set
        Member deletedMember = memberRepository.findById(created.id()).orElse(null);
        assertNotNull(deletedMember);
        assertNotNull(deletedMember.getDeletedAt());

        // And should not be findable by service methods
        assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.getMemberDetail(created.id())
        );
    }

    @Test
    void shouldThrowResourceNotFoundException_WhenDeletingNonExistentMember() {
        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.deleteMember(999L)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
    }

    @Test
    void shouldThrowBusinessRuleException_WhenDeletingMemberWithActiveLoans() {
        // Given
        MemberCreate memberRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail member = memberService.createMember(memberRequest);

        // Create a book
        Book book = new Book("Test Book", "Test Author", "1234567890", 2023, 1);
        book.setStatus(BookStatus.AVAILABLE);
        Book savedBook = bookRepository.save(book);

        // Create an active loan
        Loan loan = new Loan(savedBook, memberRepository.findById(member.id()).orElse(null), OffsetDateTime.now().plusDays(14));
        loanRepository.save(loan);

        // When & Then
        BusinessRuleException exception = assertThrows(
                BusinessRuleException.class,
                () -> memberService.deleteMember(member.id())
        );
        assertEquals("Cannot delete member with active loans", exception.getMessage());
    }

    @Test
    void shouldClearPenalty_WhenMemberExists() {
        // Given
        MemberCreate createRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail created = memberService.createMember(createRequest);
        
        // Manually set penalty in database
        Member member = memberRepository.findById(created.id()).orElse(null);
        assertNotNull(member);
        member.setPenaltyUntil(OffsetDateTime.now().plusDays(7));
        member.setStatus(MemberStatus.SUSPENDED);
        memberRepository.save(member);

        // When
        MemberDetail result = memberService.clearPenalty(created.id());

        // Then
        assertNotNull(result);
        assertEquals("ACTIVE", result.status());
        assertNull(result.penaltyUntil());

        // Verify database state
        Member clearedMember = memberRepository.findById(created.id()).orElse(null);
        assertNotNull(clearedMember);
        assertEquals(MemberStatus.ACTIVE, clearedMember.getStatus());
        assertNull(clearedMember.getPenaltyUntil());
    }

    @Test
    void shouldWork_WhenClearingPenaltyForMemberWithoutPenalty() {
        // Given
        MemberCreate createRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail created = memberService.createMember(createRequest);

        // When
        MemberDetail result = memberService.clearPenalty(created.id());

        // Then
        assertNotNull(result);
        assertEquals("ACTIVE", result.status());
        assertNull(result.penaltyUntil());

        // Verify database state
        Member member = memberRepository.findById(created.id()).orElse(null);
        assertNotNull(member);
        assertEquals(MemberStatus.ACTIVE, member.getStatus());
        assertNull(member.getPenaltyUntil());
    }

    @Test
    void shouldThrowResourceNotFoundException_WhenClearingPenaltyForNonExistentMember() {
        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.clearPenalty(999L)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
    }

    @Test
    void shouldReturnMemberEntity_WhenGettingExistingMemberById() {
        // Given
        MemberCreate createRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail created = memberService.createMember(createRequest);

        // When
        Member result = memberService.getMemberEntityById(created.id());

        // Then
        assertNotNull(result);
        assertEquals(created.id(), result.getId());
        assertEquals("John Doe", result.getName());
        assertEquals("john.doe@example.com", result.getEmail());
        assertEquals(MemberStatus.ACTIVE, result.getStatus());
    }

    @Test
    void shouldThrowResourceNotFoundException_WhenGettingNonExistentMemberEntity() {
        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.getMemberEntityById(999L)
        );
        assertTrue(exception.getMessage().contains("Member not found with id: 999"));
    }

    @Test
    void shouldNotReturnDeletedMember_WhenGettingMemberEntityById() {
        // Given
        MemberCreate createRequest = new MemberCreate("John Doe", "john.doe@example.com");
        MemberDetail created = memberService.createMember(createRequest);
        
        // Soft delete the member
        memberService.deleteMember(created.id());

        // When & Then
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> memberService.getMemberEntityById(created.id())
        );
        assertTrue(exception.getMessage().contains("Member not found with id: " + created.id()));
    }
}
