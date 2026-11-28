package az.wcu.accessflow.web;

import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

// Данные для меню на каждой странице: кто вошёл и какая у него роль
@ControllerAdvice
public class NavAdvice {

    @ModelAttribute
    public void addNavData(Authentication auth, Model model) {
        if (auth == null) {
            return; // страницы входа и регистрации
        }
        model.addAttribute("navUser", auth.getName());
        model.addAttribute("navAdmin", hasRole(auth, "ROLE_ADMIN"));
        model.addAttribute("navReviewer", hasRole(auth, "ROLE_REVIEWER"));
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> role.equals(a.getAuthority()));
    }
}
