package az.wcu.accessflow.web;

import az.wcu.accessflow.service.GrantService;
import az.wcu.accessflow.service.RuleViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

// All access grants and suspension. /admin/** is for the ADMIN role only (SecurityConfig)
@Controller
public class AdminGrantController {

    private final GrantService grantService;

    public AdminGrantController(GrantService grantService) {
        this.grantService = grantService;
    }

    @GetMapping("/admin/grants")
    public String list(Model model) {
        model.addAttribute("grants", grantService.findAll());
        return "admin/grants";
    }

    @PostMapping("/admin/grants/{id}/suspend")
    public String suspend(@PathVariable("id") Long id,
                          @RequestParam(name = "reason", required = false) String reason,
                          Principal principal, RedirectAttributes ra) {
        try {
            grantService.suspend(principal.getName(), id, reason);
            ra.addFlashAttribute("success", "Access #" + id + " suspended");
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/grants";
    }
}
