package az.wcu.accessflow.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    // Главная страница — каталог систем
    @GetMapping("/")
    public String home() {
        return "redirect:/systems";
    }
}
