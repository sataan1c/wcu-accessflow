package az.wcu.accessflow.web;

import az.wcu.accessflow.domain.AccessRequest;
import az.wcu.accessflow.domain.RequestStatus;
import az.wcu.accessflow.service.CatalogService;
import az.wcu.accessflow.service.ReportService;
import az.wcu.accessflow.service.RequestFilter;
import az.wcu.accessflow.service.RequestService;
import az.wcu.accessflow.service.RuleViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.format.DateTimeFormatter;
import java.util.List;

// Отчёт: две цифры, список заявок по фильтру и выгрузка CSV.
// Список и CSV строятся через тот же requestService.search(), что и страница /requests,
// поэтому пользователь видит в отчёте и в файле только то, что ему разрешено.
@Controller
public class ReportController {

    private static final DateTimeFormatter CREATED_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final RequestService requestService;
    private final ReportService reportService;
    private final CatalogService catalog;

    public ReportController(RequestService requestService, ReportService reportService, CatalogService catalog) {
        this.requestService = requestService;
        this.reportService = reportService;
        this.catalog = catalog;
    }

    @GetMapping("/report")
    public String report(@ModelAttribute("filter") RequestFilter filter, Principal principal, Model model) {
        String username = principal.getName();

        // Две цифры сверху страницы
        model.addAttribute("pending", reportService.pendingCount(username));
        model.addAttribute("active", reportService.activeAccessCount(username));

        // Таблица заявок по фильтру
        try {
            model.addAttribute("requests", requestService.search(username, filter));
        } catch (RuleViolationException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("requests", List.of());
        }

        // Для формы фильтров (выпадающие списки)
        model.addAttribute("systems", catalog.allSystems());
        model.addAttribute("statuses", RequestStatus.values());
        return "report";
    }

    @GetMapping("/report/csv")
    public ResponseEntity<String> csv(@ModelAttribute("filter") RequestFilter filter, Principal principal) {
        List<AccessRequest> requests;
        try {
            requests = requestService.search(principal.getName(), filter);
        } catch (RuleViolationException e) {
            return ResponseEntity.badRequest()
                    .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                    .body(e.getMessage());
        }

        StringBuilder csv = new StringBuilder();
        csv.append("No,Applicant,System,Level,Status,Created,End date\r\n");
        for (AccessRequest r : requests) {
            csv.append(String.join(",",
                    cell(r.getId()),
                    cell(r.getAuthor().getUsername()),
                    cell(r.getSystem().getName()),
                    cell(r.getLevel().getName()),
                    cell(r.getStatus().getLabel()),
                    cell(r.getCreatedAt().format(CREATED_FORMAT)),
                    cell(r.getEndDate())
            )).append("\r\n");
        }
        // Обоснование и причину отказа не выгружаем: это лишние личные данные

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"requests.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString());
    }

    // Одно значение CSV: защита от формул и экранирование
    static String cell(Object value) {
        if (value == null) {
            return "";
        }
        String s = value.toString();

        // Защита от CSV-инъекции: значение, которое начинается с = + - @,
        // Excel может выполнить как формулу. Апостроф превращает его в обычный текст
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }

        // Если в значении есть запятая, кавычка или перенос строки — берём в кавычки,
        // а кавычки внутри удваиваем
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}