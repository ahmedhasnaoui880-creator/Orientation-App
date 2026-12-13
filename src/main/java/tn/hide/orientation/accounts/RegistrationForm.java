package tn.hide.orientation.accounts;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Data typed in the registration form (FR-1.1).
 * NFR-4 input validation: the rules are checked on the SERVER by Jakarta Bean Validation,
 * because the HTML checks (type="email", minlength) can be bypassed by sending the request directly.
 * NFR-5: only email, password and consent are collected.
 */
public class RegistrationForm {

    @NotBlank(message = "L'email est obligatoire.")
    @Email(message = "Format d'email invalide.")
    @Size(max = 254, message = "L'email est trop long.")
    private String email;

    @NotBlank(message = "Le mot de passe est obligatoire.")
    @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caracteres.")
    private String password;

    @AssertTrue(message = "Le consentement est obligatoire.")
    private boolean consent;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public boolean isConsent() { return consent; }
    public void setConsent(boolean consent) { this.consent = consent; }
}
