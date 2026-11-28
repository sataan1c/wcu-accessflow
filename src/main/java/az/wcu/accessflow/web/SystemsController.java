package az.wcu.accessflow.web;

import az.wcu.accessflow.service.CatalogService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SystemsController {

    private final CatalogService catalog;

    public SystemsController(CatalogService catalog) {
        this.catalog = catalog;
    }

    // Каталог: только неархивные системы
    @GetMapping("/systems")
    public String systems(Model model) {
        model.addAttribute("systems", catalog.activeSystems());
        return "systems";
    }
}
