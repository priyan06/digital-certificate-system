package com.college.certsystem.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class PageController {

    @GetMapping("/")
    public String home() {
        return "forward:/index.html";
    }

    @GetMapping("/login")
    public String login() {
        return "forward:/login.html";
    }

    @GetMapping("/admin")
    public String admin() {
        return "forward:/admin/index.html";
    }

    @GetMapping("/student")
    public String student() {
        return "forward:/student/index.html";
    }

    @GetMapping("/sign")
    public String sign() {
        return "forward:/signing/sign.html";
    }

    @GetMapping("/verify")
    public String verify() {
        return "forward:/verification/verify.html";
    }

    @GetMapping("/verify/{certNumber}")
    public String verifyByPath(@PathVariable String certNumber) {
        return "redirect:/verify?code=" + certNumber;
    }
}
