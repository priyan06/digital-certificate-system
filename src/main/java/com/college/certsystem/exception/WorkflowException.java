package com.college.certsystem.exception;

import org.springframework.http.HttpStatus;

public class WorkflowException extends ApiException {
    public WorkflowException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
