package tn.hide.orientation.engagement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import tn.hide.orientation.accounts.Student;
import tn.hide.orientation.accounts.User;
import tn.hide.orientation.accounts.UserRepository;
import tn.hide.orientation.catalog.Opportunity;
import tn.hide.orientation.catalog.OpportunityRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WishlistServiceTest {

    @Mock
    private WishlistRepository repo;
    @Mock
    private UserRepository users;
    @Mock
    private OpportunityRepository opportunities;

    private WishlistService service;
    private Student student;

    @BeforeEach
    void setUp() {
        service = new WishlistService(repo, users, opportunities);
        student = mock(Student.class);
    }

    @Test
    void studentIdByEmail_student_returnsItsId() {
        when(student.getId()).thenReturn(7L);
        when(users.findByEmail("a@etu.tn")).thenReturn(Optional.of(student));
        org.junit.jupiter.api.Assertions.assertEquals(7L, service.studentIdByEmail("a@etu.tn"));
    }

    @Test
    void studentIdByEmail_unknownOrNotAStudent_isForbidden() {
        when(users.findByEmail("x@etu.tn")).thenReturn(Optional.empty());
        when(users.findByEmail("admin@demo.tn")).thenReturn(Optional.of(mock(tn.hide.orientation.accounts.Admin.class)));
        for (String email : List.of("x@etu.tn", "admin@demo.tn")) {
            org.springframework.web.server.ResponseStatusException e = org.junit.jupiter.api.Assertions.assertThrows(
                org.springframework.web.server.ResponseStatusException.class, () -> service.studentIdByEmail(email));
            org.junit.jupiter.api.Assertions.assertEquals(403, e.getStatusCode().value());
        }
    }

    @Test
    void add_openOpportunity_appendsAtCountPlusOne() {
        Opportunity opp = mockOpportunity(10L, true);
        when(users.findById(1L)).thenReturn(Optional.of(student));
        when(opportunities.findById(10L)).thenReturn(Optional.of(opp));
        when(repo.existsByStudentIdAndOpportunityId(1L, 10L)).thenReturn(false);
        when(repo.countByStudentId(1L)).thenReturn(2L);
        WishlistItem saved = newItem(30L, student, opp, 3);
        when(repo.findByStudentIdOrderByRankAsc(1L)).thenReturn(List.of(saved));

        List<WishlistItem> result = service.add(1L, 10L);

        ArgumentCaptor<WishlistItem> captor = ArgumentCaptor.forClass(WishlistItem.class);
        verify(repo).save(captor.capture());
        assertEquals(3, captor.getValue().getRank());
        assertEquals(WishlistStatus.INTERESTED, captor.getValue().getStatus());
        assertEquals(1, result.size());
    }

    @Test
    void add_duplicateOpportunity_isIdempotent() {
        Opportunity opp = mockOpportunity(10L, true);
        WishlistItem existing = newItem(100L, student, opp, 1);
        when(users.findById(1L)).thenReturn(Optional.of(student));
        when(opportunities.findById(10L)).thenReturn(Optional.of(opp));
        when(repo.existsByStudentIdAndOpportunityId(1L, 10L)).thenReturn(true);
        when(repo.findByStudentIdOrderByRankAsc(1L)).thenReturn(List.of(existing));

        List<WishlistItem> result = service.add(1L, 10L);

        verify(repo, never()).save(any());
        assertEquals(List.of(existing), result);
    }

    @Test
    void add_closedOpportunity_throwsOpportunityNotAvailableException() {
        Opportunity closed = mockOpportunity(11L, false);
        when(users.findById(1L)).thenReturn(Optional.of(student));
        when(opportunities.findById(11L)).thenReturn(Optional.of(closed));
        when(repo.existsByStudentIdAndOpportunityId(1L, 11L)).thenReturn(false);

        assertThrows(OpportunityNotAvailableException.class, () -> service.add(1L, 11L));
        verify(repo, never()).save(any());
    }

    @Test
    void add_missingOpportunity_throwsOpportunityNotAvailableException() {
        when(users.findById(1L)).thenReturn(Optional.of(student));
        when(opportunities.findById(99L)).thenReturn(Optional.empty());

        assertThrows(OpportunityNotAvailableException.class, () -> service.add(1L, 99L));
        verify(repo, never()).save(any());
    }

    @Test
    void add_nonStudentUser_throwsIllegalArgumentException() {
        User admin = mock(User.class);
        when(users.findById(2L)).thenReturn(Optional.of(admin));

        assertThrows(IllegalArgumentException.class, () -> service.add(2L, 10L));
        verify(repo, never()).save(any());
    }

    @Test
    void remove_deletesItemAndCompactsRemainingRanks() {
        WishlistItem i1 = newItem(1L, student, mockOpportunity(10L, true), 1);
        WishlistItem i2 = newItem(2L, student, mockOpportunity(20L, true), 2);
        WishlistItem i3 = newItem(3L, student, mockOpportunity(30L, true), 3);

        when(repo.findByIdAndStudentId(2L, 1L)).thenReturn(Optional.of(i2));
        when(repo.findByStudentIdOrderByRankAsc(1L)).thenReturn(List.of(i1, i3));

        List<WishlistItem> remaining = service.remove(1L, 2L);

        verify(repo).delete(i2);
        verify(repo).flush();
        verify(repo).saveAll(List.of(i1, i3));
        assertEquals(List.of(1L, 3L), remaining.stream().map(WishlistItem::getId).toList());
        assertEquals(List.of(1, 2), remaining.stream().map(WishlistItem::getRank).toList());
    }

    @Test
    void setRank_movesItemUpAndDownAndClampsOutOfBounds() {
        WishlistItem i1 = newItem(1L, student, mockOpportunity(10L, true), 1);
        WishlistItem i2 = newItem(2L, student, mockOpportunity(20L, true), 2);
        WishlistItem i3 = newItem(3L, student, mockOpportunity(30L, true), 3);

        when(repo.findByIdAndStudentId(3L, 1L)).thenReturn(Optional.of(i3));
        when(repo.findByStudentIdOrderByRankAsc(1L)).thenReturn(List.of(i1, i2, i3));

        List<WishlistItem> movedUp = service.setRank(1L, 3L, 1);
        assertEquals(List.of(3L, 1L, 2L), movedUp.stream().map(WishlistItem::getId).toList());
        assertEquals(List.of(1, 2, 3), movedUp.stream().map(WishlistItem::getRank).toList());

        when(repo.findByStudentIdOrderByRankAsc(1L)).thenReturn(movedUp);
        List<WishlistItem> clampedHigh = service.setRank(1L, 3L, 99);
        assertEquals(List.of(1L, 2L, 3L), clampedHigh.stream().map(WishlistItem::getId).toList());
        assertEquals(List.of(1, 2, 3), clampedHigh.stream().map(WishlistItem::getRank).toList());

        when(repo.findByStudentIdOrderByRankAsc(1L)).thenReturn(clampedHigh);
        List<WishlistItem> clampedLow = service.setRank(1L, 3L, 0);
        assertEquals(List.of(3L, 1L, 2L), clampedLow.stream().map(WishlistItem::getId).toList());
        assertEquals(List.of(1, 2, 3), clampedLow.stream().map(WishlistItem::getRank).toList());
    }

    @ParameterizedTest
    @MethodSource("allowedTransitions")
    void setStatus_allowedTransition_updatesStatus(WishlistStatus from, WishlistStatus to) {
        WishlistItem item = newItem(5L, student, mockOpportunity(10L, true), 1);
        item.setStatus(from);
        when(repo.findByIdAndStudentId(5L, 1L)).thenReturn(Optional.of(item));
        when(repo.save(item)).thenReturn(item);

        WishlistItem updated = service.setStatus(1L, 5L, to);

        assertEquals(to, updated.getStatus());
        verify(repo).save(item);
    }

    static Stream<Arguments> allowedTransitions() {
        return Stream.of(
                Arguments.of(WishlistStatus.INTERESTED, WishlistStatus.PREPARING),
                Arguments.of(WishlistStatus.INTERESTED, WishlistStatus.APPLIED),
                Arguments.of(WishlistStatus.PREPARING, WishlistStatus.APPLIED),
                Arguments.of(WishlistStatus.PREPARING, WishlistStatus.INTERESTED),
                Arguments.of(WishlistStatus.APPLIED, WishlistStatus.ACCEPTED),
                Arguments.of(WishlistStatus.APPLIED, WishlistStatus.REJECTED),
                Arguments.of(WishlistStatus.APPLIED, WishlistStatus.PREPARING)
        );
    }

    @ParameterizedTest
    @MethodSource("sameStatusNoOps")
    void setStatus_sameStatus_isNoOp(WishlistStatus status) {
        WishlistItem item = newItem(5L, student, mockOpportunity(10L, true), 1);
        item.setStatus(status);
        when(repo.findByIdAndStudentId(5L, 1L)).thenReturn(Optional.of(item));

        WishlistItem result = service.setStatus(1L, 5L, status);

        assertEquals(status, result.getStatus());
        verify(repo, never()).save(any());
    }

    static Stream<WishlistStatus> sameStatusNoOps() {
        return Stream.of(WishlistStatus.values());
    }

    @ParameterizedTest
    @MethodSource("invalidTransitions")
    void setStatus_invalidTransition_throws(WishlistStatus from, WishlistStatus to) {
        WishlistItem item = newItem(5L, student, mockOpportunity(10L, true), 1);
        item.setStatus(from);
        when(repo.findByIdAndStudentId(5L, 1L)).thenReturn(Optional.of(item));

        assertThrows(InvalidStatusTransitionException.class, () -> service.setStatus(1L, 5L, to));
        assertEquals(from, item.getStatus());
        verify(repo, never()).save(any());
    }

    static Stream<Arguments> invalidTransitions() {
        return Stream.of(
                Arguments.of(WishlistStatus.INTERESTED, WishlistStatus.ACCEPTED),
                Arguments.of(WishlistStatus.INTERESTED, WishlistStatus.REJECTED),
                Arguments.of(WishlistStatus.PREPARING, WishlistStatus.ACCEPTED),
                Arguments.of(WishlistStatus.PREPARING, WishlistStatus.REJECTED),
                Arguments.of(WishlistStatus.APPLIED, WishlistStatus.INTERESTED),
                Arguments.of(WishlistStatus.ACCEPTED, WishlistStatus.INTERESTED),
                Arguments.of(WishlistStatus.ACCEPTED, WishlistStatus.PREPARING),
                Arguments.of(WishlistStatus.ACCEPTED, WishlistStatus.APPLIED),
                Arguments.of(WishlistStatus.ACCEPTED, WishlistStatus.REJECTED),
                Arguments.of(WishlistStatus.REJECTED, WishlistStatus.INTERESTED),
                Arguments.of(WishlistStatus.REJECTED, WishlistStatus.PREPARING),
                Arguments.of(WishlistStatus.REJECTED, WishlistStatus.APPLIED),
                Arguments.of(WishlistStatus.REJECTED, WishlistStatus.ACCEPTED),
                Arguments.of(WishlistStatus.INTERESTED, null)
        );
    }

    @Test
    void ownershipViolation_throwsNotFoundForRankStatusAndRemove() {
        when(repo.findByIdAndStudentId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(WishlistItemNotFoundException.class, () -> service.setRank(1L, 99L, 1));
        assertThrows(WishlistItemNotFoundException.class, () -> service.setStatus(1L, 99L, WishlistStatus.PREPARING));
        assertThrows(WishlistItemNotFoundException.class, () -> service.remove(1L, 99L));

        verify(repo, never()).save(any());
        verify(repo, never()).saveAll(any());
        verify(repo, never()).delete(any());
    }

    @Test
    void list_retainsClosedOpportunitiesAndExposesOpenFlag() {
        WishlistItem openItem = newItem(1L, student, mockOpportunity(10L, true), 1);
        WishlistItem closedItem = newItem(2L, student, mockOpportunity(20L, false), 2);
        when(repo.findByStudentIdOrderByRankAsc(1L)).thenReturn(List.of(openItem, closedItem));

        List<WishlistItem> items = service.list(1L);

        assertEquals(2, items.size());
        assertTrue(items.get(0).isOpportunityOpen());
        assertFalse(items.get(1).isOpportunityOpen());
    }

    private static Opportunity mockOpportunity(Long id, boolean open) {
        Opportunity opp = mock(Opportunity.class);
        when(opp.isOpen()).thenReturn(open);
        return opp;
    }

    private static WishlistItem newItem(Long id, Student student, Opportunity opp, int rank) {
        WishlistItem item = new WishlistItem(student, opp, rank);
        ReflectionTestUtils.setField(item, "id", id);
        return item;
    }
}