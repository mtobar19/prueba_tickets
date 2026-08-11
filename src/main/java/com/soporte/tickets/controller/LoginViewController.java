package com.soporte.tickets.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginViewController {

    // Maneja la petición al inicio o al login mostrando la vista login.html
    @GetMapping({"/", "/login"})
    public String loginPage() {
        return "login"; 
    }
}