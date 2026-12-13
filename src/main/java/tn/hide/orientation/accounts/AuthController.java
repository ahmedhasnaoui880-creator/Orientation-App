package tn.hide.orientation.accounts;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** UC1 Register and log in (sequence SD0, phase 1). */
@Controller
public class AuthController {
    private final AuthService auth;
    /** Stores the logged-in user in the HTTP session, where Spring Security reads it on every next request. */
    private final SecurityContextRepository sessionStore = new HttpSessionSecurityContextRepository();

    public AuthController(AuthService auth) { this.auth = auth; }

    @GetMapping("/login") public String login() { return "login"; }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegistrationForm());
        return "register";
    }

    /** SD0 message 2: submitRegistration(email, password, consent). @Valid checks RegistrationForm (NFR-4). */
    @PostMapping("/register")
    public String submitRegistration(@Valid @ModelAttribute("form") RegistrationForm form, BindingResult result) {
        if (result.hasErrors()) return "register";
        try {
            auth.register(form.getEmail(), form.getPassword());
        } catch (IllegalArgumentException e) {
            result.rejectValue("email", "duplicate", e.getMessage());
            return "register";
        }
        return "redirect:/login?registered";
    }

    /** SD0 message 12: submitLogin(email, password). */
    @PostMapping("/login")
    public String submitLogin(@RequestParam String email, @RequestParam String password,
                              HttpServletRequest request, HttpServletResponse response) {
        UsernamePasswordAuthenticationToken token;
        try {
            token = auth.authenticate(email, password);
        } catch (BadCredentialsException e) {
            return "redirect:/login?error";                      // SD0 messages 22-24
        }
        request.getSession(true);
        request.changeSessionId();                               // new session id after login (session fixation)
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(token);
        SecurityContextHolder.setContext(context);
        sessionStore.saveContext(context, request, response);   // the user stays logged in on the next requests
        return "redirect:/";                                     // SD0 message 20
    }
}
