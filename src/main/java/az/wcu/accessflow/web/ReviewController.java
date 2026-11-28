package az.wcu.accessflow.web;

import az.wcu.accessflow.service.ReviewService;
import az.wcu.accessflow.service.RuleViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

// Панель согласующего. Доступ к /review/** только у роли REVIEWER (SecurityConfig)
@Controller
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/review")
    public String panel(Principal principal, Model model) {
        model.addAttribute("systems", reviewService.systemsOf(principal.getName()));
        model.addAttribute("requests", reviewService.pendingFor(principal.getName()));
        return "review/panel";
    }

    @PostMapping("/review/{id}/approve")
    public String approve(@PathVariable("id") Long id, Principal principal, RedirectAttributes ra) {
        try {
            reviewService.approve(principal.getName(), id);
            ra.addFlashAttribute("success", "Request #" + id + " approved");
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/review";
    }

    @PostMapping("/review/{id}/reject")
    public String reject(@PathVariable("id") Long id,
                         @RequestParam(name = "reason", required = false) String reason,
                         Principal principal, RedirectAttributes ra) {
        try {
            reviewService.reject(principal.getName(), id, reason);
            ra.addFlashAttribute("success", "Request #" + id + " rejected");
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/review";
    }
}
