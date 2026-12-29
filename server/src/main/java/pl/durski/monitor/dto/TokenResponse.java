package pl.durski.monitor.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
