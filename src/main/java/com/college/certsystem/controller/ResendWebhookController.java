package com.college.certsystem.controller;

import com.college.certsystem.email.ResendEmailService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/webhooks/resend")
public class ResendWebhookController {

    private final ResendEmailService emailService;

    public ResendWebhookController(ResendEmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> receive(@RequestBody JsonNode payload) {
        String type = payload.path("type").asText("");
        String emailId = payload.path("data").path("email_id").asText("");
        if (!type.isEmpty() && !emailId.isEmpty()) {
            emailService.handleWebhookEvent(type, emailId);
        }
        return ResponseEntity.ok(Map.of("status", "ok"));
    }
}
