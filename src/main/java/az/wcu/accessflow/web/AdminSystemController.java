package az.wcu.accessflow.web;

import az.wcu.accessflow.service.CatalogService;
import az.wcu.accessflow.service.RuleViolationException;
import az.wcu.accessflow.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Управление каталогом. Доступ к /admin/** только у роли ADMIN (SecurityConfig)
@Controller
public class AdminSystemController {

    private final CatalogService catalog;
    private final UserService userService;

    public AdminSystemController(CatalogService catalog, UserService userService) {
        this.catalog = catalog;
        this.userService = userService;
    }

    @GetMapping("/admin/systems")
    public String list(Model model) {
        model.addAttribute("systems", catalog.allSystems());
        return "admin/systems";
    }

    @PostMapping("/admin/systems")
    public String create(@RequestParam("name") String name,
                         @RequestParam(name = "description", required = false) String description,
                         RedirectAttributes ra) {
        try {
            Long id = catalog.createSystem(name, description).getId();
            ra.addFlashAttribute("success", "System created. Now add its access levels and reviewers.");
            return "redirect:/admin/systems/" + id;
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/systems";
        }
    }

    @GetMapping("/admin/systems/{id}")
    public String edit(@PathVariable("id") Long id, Model model) {
        model.addAttribute("system", catalog.getSystem(id));
        model.addAttribute("allReviewers", userService.findReviewers());
        return "admin/system";
    }

    @PostMapping("/admin/systems/{id}")
    public String update(@PathVariable("id") Long id,
                         @RequestParam("name") String name,
                         @RequestParam(name = "description", required = false) String description,
                         RedirectAttributes ra) {
        try {
            catalog.updateSystem(id, name, description);
            ra.addFlashAttribute("success", "System saved");
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/systems/" + id;
    }

    @PostMapping("/admin/systems/{id}/archive")
    public String archive(@PathVariable("id") Long id, RedirectAttributes ra) {
        catalog.setArchived(id, true);
        ra.addFlashAttribute("success", "System archived");
        return "redirect:/admin/systems/" + id;
    }

    @PostMapping("/admin/systems/{id}/restore")
    public String restore(@PathVariable("id") Long id, RedirectAttributes ra) {
        catalog.setArchived(id, false);
        ra.addFlashAttribute("success", "System restored");
        return "redirect:/admin/systems/" + id;
    }

    @PostMapping("/admin/systems/{id}/delete")
    public String delete(@PathVariable("id") Long id, RedirectAttributes ra) {
        try {
            catalog.deleteSystem(id);
            ra.addFlashAttribute("success", "System deleted");
            return "redirect:/admin/systems";
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/systems/" + id;
        }
    }

    @PostMapping("/admin/systems/{id}/levels")
    public String addLevel(@PathVariable("id") Long id,
                           @RequestParam("name") String name,
                           RedirectAttributes ra) {
        try {
            catalog.addLevel(id, name);
            ra.addFlashAttribute("success", "Level added");
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/systems/" + id;
    }

    @PostMapping("/admin/levels/{levelId}/delete")
    public String deleteLevel(@PathVariable("levelId") Long levelId, RedirectAttributes ra) {
        Long systemId = catalog.getLevel(levelId).getSystem().getId();
        try {
            catalog.deleteLevel(levelId);
            ra.addFlashAttribute("success", "Level deleted");
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/systems/" + systemId;
    }

    @PostMapping("/admin/systems/{id}/reviewers")
    public String addReviewer(@PathVariable("id") Long id,
                              @RequestParam("userId") Long userId,
                              RedirectAttributes ra) {
        try {
            catalog.addReviewer(id, userId);
            ra.addFlashAttribute("success", "Reviewer assigned");
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/systems/" + id;
    }

    @PostMapping("/admin/reviewers/{assignmentId}/delete")
    public String removeReviewer(@PathVariable("assignmentId") Long assignmentId, RedirectAttributes ra) {
        Long systemId = catalog.removeReviewer(assignmentId);
        ra.addFlashAttribute("success", "Reviewer removed");
        return "redirect:/admin/systems/" + systemId;
    }
}
