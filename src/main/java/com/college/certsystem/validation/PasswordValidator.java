package com.college.certsystem.validation;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class PasswordValidator {

    private static final Pattern STRONG_PATTERN = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$"
    );

    public boolean isStrong(String password) {
        return password != null && STRONG_PATTERN.matcher(password).matches();
    }

    public String policyMessage() {
        return "Password must be 8-72 characters and include uppercase, lowercase, digit, and special character.";
    }
}
