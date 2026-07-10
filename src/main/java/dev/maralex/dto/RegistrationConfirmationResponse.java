package dev.maralex.dto;

public class RegistrationConfirmationResponse {
    private String message;
    private String username;

    public RegistrationConfirmationResponse() { }

    public RegistrationConfirmationResponse(String message, String username) {
        this.message = message;
        this.username = username;
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
}
