package tn.hide.orientation.catalog;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** UC10: admin creates, edits, publishes and withdraws opportunities. /admin/** is ADMIN-only (SecurityConfig). */
@Controller
@RequestMapping("/admin/opportunities")
public class AdminOpportunityController {
    private static final Map<String, String> CRITERION_LABELS = new LinkedHashMap<>();
    static {
        CRITERION_LABELS.put("MIN_AVERAGE", "Moyenne du bac minimale (ex. 14)");
        CRITERION_LABELS.put("MIN_SCORE_FG", "Score FG minimal (ex. 110.5)");
        CRITERION_LABELS.put("ACCEPTED_DEGREE", "Diplomes/sections acceptes (ex. INFO,MATH)");
        CRITERION_LABELS.put("FIELD", "Domaine (ex. Informatique)");
        CRITERION_LABELS.put("MAX_AGE", "Age maximum (ex. 20)");
        CRITERION_LABELS.put("LANGUAGE_LEVEL", "Langue minimale (ex. EN:B2)");
    }

    private final CatalogService catalog;

    public AdminOpportunityController(CatalogService catalog) { this.catalog = catalog; }

    @GetMapping
    public String list(Model model) {
        catalog.expireOverdue();
        model.addAttribute("opportunities", catalog.findAllForAdmin());
        return "catalog/admin-list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        fill(model, new OpportunityForm(), null, null);
        return "catalog/admin-form";
    }

    @PostMapping
    public String create(@ModelAttribute("form") OpportunityForm form,
                         @RequestParam(defaultValue = "draft") String action,
                         Model model, RedirectAttributes redirect) {
        try {
            boolean publish = "publish".equals(action);
            catalog.create(form, publish);
            redirect.addFlashAttribute("success", publish ? "Opportunite publiee." : "Brouillon enregistre.");
            return "redirect:/admin/opportunities";
        } catch (IllegalArgumentException e) {
            fill(model, form, e.getMessage(), null);
            return "catalog/admin-form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        fill(model, catalog.formFor(id), null, id);
        return "catalog/admin-form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @ModelAttribute("form") OpportunityForm form,
                         @RequestParam(defaultValue = "draft") String action,
                         Model model, RedirectAttributes redirect) {
        try {
            boolean publish = "publish".equals(action);
            catalog.update(id, form, publish);
            redirect.addFlashAttribute("success", publish ? "Opportunite publiee." : "Modifications enregistrees.");
            return "redirect:/admin/opportunities";
        } catch (IllegalArgumentException e) {
            fill(model, form, e.getMessage(), id);
            return "catalog/admin-form";
        }
    }

    @PostMapping("/{id}/publish")
    public String publish(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            catalog.publishById(id);
            redirect.addFlashAttribute("success", "Opportunite publiee.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/opportunities";
    }

    @PostMapping("/{id}/withdraw")
    public String withdraw(@PathVariable Long id, RedirectAttributes redirect) {
        catalog.withdrawById(id);
        redirect.addFlashAttribute("success", "Opportunite retiree.");
        return "redirect:/admin/opportunities";
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<String> notFound(NoSuchElementException e) {
        return ResponseEntity.status(404).body(e.getMessage());
    }

    private void fill(Model model, OpportunityForm form, String error, Long editId) {
        model.addAttribute("form", form);
        model.addAttribute("levels", Level.values());
        model.addAttribute("types", List.of("PROGRAM", "TRAINING", "SCHOLARSHIP"));
        model.addAttribute("criteria", Criterion.values());
        model.addAttribute("criterionLabels", CRITERION_LABELS);
        model.addAttribute("error", error);
        model.addAttribute("editId", editId);
    }
}
