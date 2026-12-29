package com.example.csvvalidator.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves index.html for Vue Router history-mode deep links such as /history/1
 * when the frontend is packaged into the Spring Boot jar.
 */
@Controller
public class SpaForwardController {

    @GetMapping("/history/{id}")
    public String forwardHistoryDetail() {
        return "forward:/index.html";
    }
}
