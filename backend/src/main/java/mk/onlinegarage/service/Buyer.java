package mk.onlinegarage.service;

public record Buyer(Long userId, String sessionId) {
    public boolean loggedIn() { return userId != null; }
}
