package az.wcu.accessflow.web;

import az.wcu.accessflow.domain.AccessRequest;
import az.wcu.accessflow.domain.ApplicationSystem;
import az.wcu.accessflow.domain.RequestStatus;
import az.wcu.accessflow.service.CatalogService;
import az.wcu.accessflow.service.RequestFilter;
import az.wcu.accessflow.service.RequestService;
import az.wcu.accessflow.service.RuleViolationException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@Controller
public class RequestController {

    private final RequestService requestService;
    private final CatalogService catalog;

    public RequestController(RequestService requestService, CatalogService catalog) {
        this.requestService = requestService;
        this.catalog = catalog;
    }

    // Все заявки, которые пользователь имеет право видеть, с поиском и фильтрами.
    // Админ видит всё, согласующий — свои системы, заявитель — свои заявки
    @GetMapping("/requests")
    public String list(@ModelAttribute("filter") RequestFilter filter, Principal principal, Model model) {
        try {
            model.addAttribute("requests", requestService.search(principal.getName(), filter));
        } catch (RuleViolationException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("requests", List.of());
        }
        // Для формы фильтров (выпадающие списки)
        model.addAttribute("systems", catalog.allSystems());
        model.addAttribute("statuses", RequestStatus.values());
        return "requests/list";
    }

    // Мои заявки и мои доступы
    @GetMapping("/requests/my")
    public String myRequests(Principal principal, Model model) {
        model.addAttribute("requests", requestService.myRequests(principal.getName()));
        model.addAttribute("grants", requestService.myGrants(principal.getName()));
        return "requests/my";
    }

    // Детали заявки: права проверяет сервис
    @GetMapping("/requests/{id}")
    public String details(@PathVariable("id") Long id, Principal principal, Model model) {
        AccessRequest request = requestService.getForView(principal.getName(), id);
        model.addAttribute("req", request);
        model.addAttribute("history", requestService.historyOf(request));
        model.addAttribute("isAuthor", requestService.isAuthor(request, principal.getName()));
        return "requests/details";
    }

    @GetMapping("/requests/new")
    public String newForm(@RequestParam("systemId") Long systemId, Model model, RedirectAttributes ra) {
        ApplicationSystem system = catalog.getSystem(systemId);
        if (system.isArchived()) {
            ra.addFlashAttribute("error", "This system is archived and does not accept new requests");
            return "redirect:/systems";
        }
        model.addAttribute("form", new RequestForm());
        fillForm(model, system, "/requests");
        return "requests/form";
    }

    @PostMapping("/requests")
    public String create(@RequestParam("systemId") Long systemId,
                         @RequestParam(name = "action", defaultValue = "draft") String action,
                         @Valid @ModelAttribute("form") RequestForm form,
                         BindingResult result,
                         Principal principal, Model model, RedirectAttributes ra) {
        ApplicationSystem system = catalog.getSystem(systemId);
        if (result.hasErrors()) {
            fillForm(model, system, "/requests");
            return "requests/form";
        }
        AccessRequest saved;
        try {
            saved = requestService.createDraft(principal.getName(), systemId, form);
        } catch (RuleViolationException e) {
            model.addAttribute("error", e.getMessage());
            // После ошибки транзакция откатилась и Hibernate очистил сессию,
            // поэтому систему загружаем заново, иначе её уровни не прочитать
            fillForm(model, catalog.getSystem(systemId), "/requests");
            return "requests/form";
        }
        return afterSave(saved, action, principal, ra);
    }

    @GetMapping("/requests/{id}/edit")
    public String editForm(@PathVariable("id") Long id, Principal principal, Model model, RedirectAttributes ra) {
        AccessRequest request;
        try {
            request = requestService.getOwnDraft(principal.getName(), id);
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/requests/" + id;
        }
        RequestForm form = new RequestForm();
        form.setLevelId(request.getLevel().getId());
        form.setJustification(request.getJustification());
        form.setEndDate(request.getEndDate());
        model.addAttribute("form", form);
        fillForm(model, request.getSystem(), "/requests/" + id);
        return "requests/form";
    }

    @PostMapping("/requests/{id}")
    public String update(@PathVariable("id") Long id,
                         @RequestParam(name = "action", defaultValue = "draft") String action,
                         @Valid @ModelAttribute("form") RequestForm form,
                         BindingResult result,
                         Principal principal, Model model, RedirectAttributes ra) {
        AccessRequest request;
        try {
            request = requestService.getOwnDraft(principal.getName(), id);
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/requests/" + id;
        }
        ApplicationSystem system = request.getSystem();
        Long systemId = system.getId();
        if (result.hasErrors()) {
            fillForm(model, system, "/requests/" + id);
            return "requests/form";
        }
        AccessRequest saved;
        try {
            saved = requestService.updateDraft(principal.getName(), id, form);
        } catch (RuleViolationException e) {
            model.addAttribute("error", e.getMessage());
            // Как и при создании: после отката систему загружаем заново
            fillForm(model, catalog.getSystem(systemId), "/requests/" + id);
            return "requests/form";
        }
        return afterSave(saved, action, principal, ra);
    }

    @PostMapping("/requests/{id}/submit")
    public String submit(@PathVariable("id") Long id, Principal principal, RedirectAttributes ra) {
        try {
            requestService.submit(principal.getName(), id);
            ra.addFlashAttribute("success", "Request submitted");
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/requests/" + id;
    }

    @PostMapping("/requests/{id}/cancel")
    public String cancel(@PathVariable("id") Long id, Principal principal, RedirectAttributes ra) {
        try {
            requestService.cancel(principal.getName(), id);
            ra.addFlashAttribute("success", "Request cancelled");
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/requests/" + id;
    }

    @PostMapping("/requests/{id}/delete")
    public String delete(@PathVariable("id") Long id, Principal principal, RedirectAttributes ra) {
        try {
            requestService.deleteDraft(principal.getName(), id);
            ra.addFlashAttribute("success", "Draft deleted");
            return "redirect:/requests/my";
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/requests/" + id;
        }
    }

    // Черновик сохранён; если нажали Submit — сразу отправляем
    private String afterSave(AccessRequest saved, String action, Principal principal, RedirectAttributes ra) {
        if (!"submit".equals(action)) {
            ra.addFlashAttribute("success", "Draft saved");
            return "redirect:/requests/" + saved.getId();
        }
        try {
            requestService.submit(principal.getName(), saved.getId());
            ra.addFlashAttribute("success", "Request submitted");
            return "redirect:/requests/" + saved.getId();
        } catch (RuleViolationException e) {
            ra.addFlashAttribute("error", "Saved as a draft, but not submitted: " + e.getMessage());
            return "redirect:/requests/" + saved.getId() + "/edit";
        }
    }

    // Общие данные для страницы формы
    private void fillForm(Model model, ApplicationSystem system, String formAction) {
        LocalDate today = LocalDate.now();
        model.addAttribute("system", system);
        model.addAttribute("formAction", formAction);
        model.addAttribute("minDate", today.plusDays(1));
        model.addAttribute("maxDate", today.plusDays(RequestService.MAX_DAYS));
    }
}
