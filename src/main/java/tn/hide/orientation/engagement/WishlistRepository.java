package tn.hide.orientation.engagement;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {

    /** The wish list page shows the provider name, and open-in-view is off: load it with the opportunity. */
    @EntityGraph(attributePaths = {"opportunity", "opportunity.provider"})
    List<WishlistItem> findByStudentIdOrderByRankAsc(Long studentId);

    boolean existsByStudentIdAndOpportunityId(Long studentId, Long opportunityId);

    @EntityGraph(attributePaths = "opportunity")
    Optional<WishlistItem> findByIdAndStudentId(Long id, Long studentId);

    long countByStudentId(Long studentId);
}