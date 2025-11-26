package com.petshopmanagementsystem.Pet.shop.management.system.DTO;

public class AuthenticationResponse {
    private String token;
    private String username;
    private String message;
    private Long expiresIn;

    public AuthenticationResponse() {
    }

    public AuthenticationResponse(String token, String username, String message, Long expiresIn) {
        this.token = token;
        this.username = username;
        this.message = message;
        this.expiresIn = expiresIn;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Long getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(Long expiresIn) {
        this.expiresIn = expiresIn;
    }
}