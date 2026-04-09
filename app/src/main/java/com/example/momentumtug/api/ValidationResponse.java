package com.example.momentumtug.api;

public class ValidationResponse {
    private boolean allowTest;
    private String message;

    public boolean isAllowTest() {
        return allowTest;
    }

    public void setAllowTest(boolean allowTest) {
        this.allowTest = allowTest;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
