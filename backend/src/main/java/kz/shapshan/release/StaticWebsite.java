package kz.shapshan.release;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@Profile("prod")
public class StaticWebsite {
    @GetMapping({
        "/",
        "/search",
        "/books/{id}",
        "/music/search",
        "/music/{id}",
        "/reports/{id}",
        "/about",
        "/methodology",
        "/privacy",
        "/demo"
    })
    public String website() {
        return "forward:/index.html";
    }
}
