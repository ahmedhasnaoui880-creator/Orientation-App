package tn.hide.orientation.engagement;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.hide.orientation.accounts.Student;
import tn.hide.orientation.accounts.User;
import tn.hide.orientation.accounts.UserRepository;
import tn.hide.orientation.catalog.Opportunity;
import tn.hide.orientation.catalog.OpportunityRepository;

@Service
public class WishlistService {
    private final WishlistRepository repo;
    private final UserRepository users;
    private final OpportunityRepository opportunities;

    public WishlistService(WishlistRepository repo, UserRepository users, OpportunityRepository opportunities) {
        this.repo = repo; this.users = users; this.opportunities = opportunities;
    }

    /** The logged-in student (by e-mail). Anyone else, admins included, is refused with HTTP 403. */
    @Transactional(readOnly = true)
    public Long studentIdByEmail(String email) {
        User user = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Compte étudiant introuvable."));
        if (!(user instanceof Student student))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé aux étudiants.");
        return student.getId();
    }

    /** R1: add only an open opportunity, idempotent, new item goes last (rank = count + 1). */
    @Transactional
    public List<WishlistItem> add(Long studentId, Long opportunityId) {
        User user = users.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Étudiant introuvable."));
        if (!(user instanceof Student student))
            throw new IllegalArgumentException("Seul un étudiant peut avoir une liste de souhaits.");
        Opportunity opportunity = opportunities.findById(opportunityId)
                .orElseThrow(() -> new OpportunityNotAvailableException(opportunityId));
        if (repo.existsByStudentIdAndOpportunityId(studentId, opportunityId))
            return repo.findByStudentIdOrderByRankAsc(studentId);
        if (!opportunity.isOpen())
            throw new OpportunityNotAvailableException(opportunityId);
        int next = (int) repo.countByStudentId(studentId) + 1;
        repo.save(new WishlistItem(student, opportunity, next));
        return repo.findByStudentIdOrderByRankAsc(studentId);
    }

    /** R7: items ordered by rank; closed opportunities stay (see WishlistItem#isOpportunityOpen). */
    @Transactional(readOnly = true)
    public List<WishlistItem> list(Long studentId) {
        return repo.findByStudentIdOrderByRankAsc(studentId);
    }

    /** R3: move to newRank (clamped to 1..n); ranks stay contiguous. */
    @Transactional
    public List<WishlistItem> setRank(Long studentId, Long itemId, int newRank) {
        WishlistItem item = find(studentId, itemId);
        List<WishlistItem> ordered = new ArrayList<>(repo.findByStudentIdOrderByRankAsc(studentId));
        ordered.removeIf(i -> Objects.equals(i.getId(), item.getId()));
        int index = Math.min(Math.max(newRank, 1), ordered.size() + 1) - 1;
        ordered.add(index, item);
        renumber(ordered);
        repo.saveAll(ordered);
        return ordered;
    }

    /** R4: same status = no-op; otherwise only the allowed transitions. */
    @Transactional
    public WishlistItem setStatus(Long studentId, Long itemId, WishlistStatus target) {
        WishlistItem item = find(studentId, itemId);
        WishlistStatus current = item.getStatus();
        if (current == target) return item;
        if (!current.canTransitionTo(target))
            throw new InvalidStatusTransitionException(current, target);
        item.setStatus(target);
        return repo.save(item);
    }

    /** R5: delete, then re-compact the remaining ranks. */
    @Transactional
    public List<WishlistItem> remove(Long studentId, Long itemId) {
        WishlistItem item = find(studentId, itemId);
        repo.delete(item);
        repo.flush();
        List<WishlistItem> remaining = new ArrayList<>(repo.findByStudentIdOrderByRankAsc(studentId));
        renumber(remaining);
        repo.saveAll(remaining);
        return remaining;
    }

    /** R6: ownership is enforced by the query; a foreign item looks like a missing one. */
    private WishlistItem find(Long studentId, Long itemId) {
        return repo.findByIdAndStudentId(itemId, studentId)
                .orElseThrow(() -> new WishlistItemNotFoundException(itemId));
    }

    /** R2: ranks are always 1..n. */
    private static void renumber(List<WishlistItem> items) {
        for (int i = 0; i < items.size(); i++) items.get(i).setRank(i + 1);
    }
}
