package mk.onlinegarage.service;

import org.springframework.http.HttpStatus;

public class ShopException extends RuntimeException {
    public final HttpStatus status;
    public ShopException(HttpStatus status, String message) { super(message); this.status = status; }
    public static ShopException conflict(String m) { return new ShopException(HttpStatus.CONFLICT, m); }
    public static ShopException invalid(String m) { return new ShopException(HttpStatus.BAD_REQUEST, m); }
    public static ShopException notFound(String m) { return new ShopException(HttpStatus.NOT_FOUND, m); }
}
