package com.example.dl2dsl2sqlfortj.dsl.validator;

import java.util.ArrayList;
import java.util.List;

public class ValidationResult {
    private boolean success = true;
    private final List<ValidationError> errors = new ArrayList<>();

    public static ValidationResult success() {
        return new ValidationResult();
    }

    public static ValidationResult error(String layer, String code, String message, String suggestion) {
        ValidationResult r = new ValidationResult();
        r.success = false;
        r.errors.add(new ValidationError(layer, code, message, suggestion));
        return r;
    }

    public void addError(String layer, String code, String message, String suggestion) {
        this.success = false;
        this.errors.add(new ValidationError(layer, code, message, suggestion));
    }

    public boolean isSuccess() { return success; }
    public List<ValidationError> getErrors() { return errors; }

    public static class ValidationError {
        private String layer;
        private String code;
        private String message;
        private String suggestion;

        public ValidationError() {}
        public ValidationError(String layer, String code, String message, String suggestion) {
            this.layer = layer; this.code = code; this.message = message; this.suggestion = suggestion;
        }
        public String getLayer() { return layer; }
        public String getCode() { return code; }
        public String getMessage() { return message; }
        public String getSuggestion() { return suggestion; }
    }
}
