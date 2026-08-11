package com.soporte.tickets.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    // Este endpoint es público y solo entrega el HTML.
    // El JavaScript del HTML se encargará de buscar los datos usando el Token.
    @GetMapping("/dashboard")
    public String vistaDashboard() {
        return "dashboard"; // Retorna src/main/resources/templates/dashboard.html
    }
}