package tn.hide.orientation.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OpportunityRepository extends JpaRepository<Opportunity, Long> {
    List<Opportunity> findByStatus(OpportunityStatus status);
    List<Opportunity> findByTitleContainingIgnoreCase(String q);
    boolean existsByTitle(String title);
}
