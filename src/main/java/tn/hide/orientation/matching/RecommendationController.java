package tn.hide.orientation.matching;

import tn.hide.orientation.profiles.ProfileService;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * UC5 "Get recommended opportunities" and UC7 "View the match explanation".
 * SD3: openRecommendations -> requestRecommendations -> MatchingService.recommend(studentId).
 */
@Controller
@RequestMapping("/recommendations")
public class RecommendationController {
    private static final Map<String, String> FIELD_LABELS = Map.of(
        "firstName", "Prenom", "lastName", "Nom", "dateOfBirth", "Date de naissance",
        "targetLevel", "Niveau vise", "bacSection", "Section du bac (page Notes du bac)", "bacAverage", "Moyenne du bac");

    private final MatchingService matching;
    private final ProfileService profiles;

    public RecommendationController(MatchingService matching, ProfileService profiles) {
        this.matching = matching;
        this.profiles = profiles;
    }

    @GetMapping
    public String recommendations(Principal principal, Model model) {
        Long studentId = profiles.studentIdByEmail(principal.getName());
        try {
            List<MatchResult> results = matching.recommend(studentId);
            model.addAttribute("results", results);
            model.addAttribute("published", matching.publishedCount());
        } catch (MatchingService.IncompleteProfileException e) {   // SD3 alt fragment: profile incomplete
            model.addAttribute("missing", e.getMissing().stream().map(f -> FIELD_LABELS.getOrDefault(f, f)).toList());
        }
        return "recommendations";
    }

    @GetMapping("/{opportunityId}")
    public String explanation(@PathVariable Long opportunityId, Principal principal, Model model) {
        Long studentId = profiles.studentIdByEmail(principal.getName());
        model.addAttribute("m", matching.explain(studentId, opportunityId));
        return "recommendation-details";
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(NoSuchElementException e, Model model) {
        model.addAttribute("missing", null);
        model.addAttribute("notFound", e.getMessage());
        return "recommendations";
    }
}
