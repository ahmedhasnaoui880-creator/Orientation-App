package tn.hide.orientation.profiles;

import tn.hide.orientation.catalog.Level;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
public class ProfileController {
    private static final Map<String, String> FIELD_LABELS = Map.of(
        "firstName", "Prénom", "lastName", "Nom", "dateOfBirth", "Date de naissance",
        "targetLevel", "Niveau visé", "bacSection", "Section du bac", "bacAverage", "Moyenne du bac");
    private static final Map<String, String> LEVEL_LABELS = Map.of(
        "BACHELOR", "Licence", "MASTER", "Master", "PHD", "Doctorat", "TRAINING", "Formation");

    private final ProfileService profiles;
    public ProfileController(ProfileService profiles) { this.profiles = profiles; }

    /** Adds the data every render of the profile page needs. */
    private void fill(Model model, Long id) {
        List<String> labels = profiles.missingFields(id).stream()
            .map(c -> FIELD_LABELS.getOrDefault(c, c)).toList();
        model.addAttribute("missing", labels);
        model.addAttribute("levels", Level.values());
        model.addAttribute("levelLabels", LEVEL_LABELS);
        model.addAttribute("averageLocked", profiles.averageComesFromGrades(id));
                model.addAttribute("scoreFG", profiles.snapshotOf(id).getScoreFG());
    }

    @GetMapping("/profile")
    public String show(Principal principal, Model model) {
        Long id = profiles.studentIdByEmail(principal.getName());
        model.addAttribute("form", profiles.getForm(id));
        fill(model, id);
        return "profile";
    }

    @PostMapping("/profile")
    public String save(Principal principal, @Valid @ModelAttribute("form") ProfileForm form,
                       BindingResult errors, Model model) {
        Long id = profiles.studentIdByEmail(principal.getName());
        if (errors.hasErrors()) {
            fill(model, id);
            return "profile";
        }
        profiles.updateProfile(id, form);
        return "redirect:/profile?saved";
    }

    // ---- Bac section and grades (FR-2.2, FR-3.1, FR-3.2) ----

    private void showGrades(Model model, Long id, String section) {
        GradesView view;
        try {
            view = profiles.gradesView(id, section);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            view = profiles.gradesView(id, null);
        }
        model.addAttribute("sections", profiles.allSections());
        model.addAttribute("grades", view);
    }

    @GetMapping("/profile/grades")
    public String grades(@RequestParam(required = false) String section, Principal principal, Model model) {
        Long id = profiles.studentIdByEmail(principal.getName());
        showGrades(model, id, section);
        return "grades";
    }

    @PostMapping("/profile/grades")
    public String saveGrades(@RequestParam String section, @RequestParam Map<String, String> params,
                             Principal principal, Model model) {
        Long id = profiles.studentIdByEmail(principal.getName());
        try {
            Map<String, BigDecimal> grades = new LinkedHashMap<>();
            for (Map.Entry<String, String> e : params.entrySet()) {
                if (!e.getKey().startsWith("grade_")) continue;
                String raw = e.getValue() == null ? "" : e.getValue().trim().replace(',', '.');
                if (raw.isEmpty()) throw new IllegalArgumentException("Toutes les notes sont obligatoires.");
                grades.put(e.getKey().substring(6), new BigDecimal(raw));
            }
            profiles.saveGrades(id, section, grades);
            return "redirect:/profile/grades?saved&section=" + URLEncoder.encode(section, StandardCharsets.UTF_8);
        } catch (NumberFormatException e) {
            model.addAttribute("error", "Une note n'est pas un nombre valide.");
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }
        showGrades(model, id, section);
        return "grades";
    }
}