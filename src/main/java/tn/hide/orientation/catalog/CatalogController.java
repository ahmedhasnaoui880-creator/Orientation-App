package tn.hide.orientation.catalog;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** UC6 search/filter the catalog and UC7 opportunity details. */
@Controller
@RequestMapping("/catalog")
public class CatalogController {
    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) { this.catalog = catalog; }

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String type,
                       @RequestParam(required = false) Level level,
                       @RequestParam(required = false) String field,
                       Model model) {
        model.addAttribute("results", catalog.search(new OpportunityFilter(keyword, type, level, field)));
        model.addAttribute("keyword", keyword);
        model.addAttribute("type", type);
        model.addAttribute("level", level);
        model.addAttribute("field", field);
        model.addAttribute("types", List.of("PROGRAM", "TRAINING", "SCHOLARSHIP"));
        model.addAttribute("levels", Level.values());
        return "catalog/list";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        Opportunity o = catalog.findDetails(id)
                .filter(x -> x.getStatus() == OpportunityStatus.PUBLISHED)
                .orElseThrow(() -> new NoSuchElementException("Opportunite introuvable : " + id));
        model.addAttribute("o", o);
        model.addAttribute("ruleLines", o.getRules().stream().map(CatalogService::describe).toList());
        return "catalog/details";
    }

    /** ?level=BOGUS (a hand-edited URL): a short French message instead of a bare JSON error. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<String> badParameter(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest()
                .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                .body("Valeur invalide pour le paramètre « " + e.getName() + " ».");
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<String> notFound(NoSuchElementException e) {
        return ResponseEntity.status(404).body(e.getMessage());
    }
}
