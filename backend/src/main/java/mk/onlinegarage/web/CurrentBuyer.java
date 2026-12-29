package mk.onlinegarage.web;

import jakarta.servlet.http.*;
import java.time.Duration;
import java.util.*;
import lombok.RequiredArgsConstructor;
import mk.onlinegarage.config.AppProperties;
import mk.onlinegarage.service.Buyer;
import org.springframework.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

@Component @RequiredArgsConstructor
class CurrentBuyer {
    static final String CART_COOKIE = "og_cart";
    private final AppProperties app;

    static Long userId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof Jwt jwt ? Long.valueOf(jwt.getSubject()) : null;
    }

    String sessionId(HttpServletRequest req) {
        var c = WebUtils.getCookie(req, CART_COOKIE);
        return c != null && c.getValue().matches("[0-9a-f-]{36}") ? c.getValue() : null;
    }

    Buyer get(HttpServletRequest req, HttpServletResponse res) {
        String session = sessionId(req);
        if (session == null) {
            session = UUID.randomUUID().toString();
            set(res, CART_COOKIE, session, Duration.ofDays(1));
        }
        return new Buyer(userId(), session);
    }

    void set(HttpServletResponse res, String name, String value, Duration age) {
        res.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value).httpOnly(true).secure(app.secureCookies()).sameSite("Lax").path("/").maxAge(age).build().toString());
    }
}
