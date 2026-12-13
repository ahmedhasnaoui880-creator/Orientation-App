package tn.hide.orientation.config;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The root URL has no page of its own: it sends each visitor to the right start page.
 * A student lands on the profile, an admin on the opportunity management, and a visitor who is not
 * logged in on the login page (the profile needs an account). After a successful login the user is
 * sent back to "/", so this one rule also decides where the login ends.
 */
@Controller
public class HomeController {
    @GetMapping("/")
    public String index(Authentication authentication) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken
                || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        boolean admin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).anyMatch("ROLE_ADMIN"::equals);
        return admin ? "redirect:/admin/opportunities" : "redirect:/profile";
    }
}
