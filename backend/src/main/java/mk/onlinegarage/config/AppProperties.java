package mk.onlinegarage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppProperties(String databaseUrl, String jwtSecret, boolean secureCookies, String demoBuyerPassword,
                            String adminPassword, int reservationMinutes, int deliveryPrice, int freeDeliveryFrom) {
    public AppProperties {
        if (jwtSecret == null || jwtSecret.length() < 32) throw new IllegalArgumentException("JWT_SECRET must have at least 32 characters");
        if (demoBuyerPassword.isBlank() || adminPassword.isBlank()) throw new IllegalArgumentException("DEMO_BUYER_PASSWORD and ADMIN_PASSWORD are required");
    }
}
