package de.rwth.matchday.notification.domain;

public record ContactInfo(String email, String phoneNumber) {
    public ContactInfo {
        email = (email == null || email.isBlank()) ? null : email.strip();
        phoneNumber = (phoneNumber == null || phoneNumber.isBlank()) ? null : phoneNumber.strip();
        if (email != null && !email.contains("@")) {
            throw new IllegalArgumentException("Invalid email format: " + email);
        }
    }

    public boolean supports(ContactChannel channel) {
        return switch (channel) {
            case EMAIL -> email != null;
            case TELEGRAM -> phoneNumber != null;
        };
    }
}