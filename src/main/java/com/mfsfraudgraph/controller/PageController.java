
package com.mfsfraudgraph.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "dashboard";
    }

    @GetMapping("/graph")
    public String graphPage() {
        return "graph";
    }

    @GetMapping("/compare")
    public String comparisonPage() {
        return "comparison";
    }

}
