package mk.onlinegarage.web;

import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import mk.onlinegarage.config.*;
import mk.onlinegarage.model.*;
import mk.onlinegarage.repo.*;
import mk.onlinegarage.service.*;
import mk.onlinegarage.web.Views.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api") @RequiredArgsConstructor @Transactional
public class AccountController {
    private static final Duration LOGIN = Duration.ofHours(12);
    record Register(@NotBlank(message = "Внеси име и презиме.") @Size(max = 120) String name,
                    @NotBlank(message = "Внеси e-mail.") @Email(message = "E-mail адресата не е исправна.") @Size(max = 160) String email,
                    @NotNull @Size(min = 8, max = 36, message = "Лозинката треба да има од 8 до 36 знаци.") String password,
                    String size, @AssertTrue(message = "Потребна е согласност за чување на податоците.") boolean consent) {}
    record Login(@NotBlank(message = "Внеси e-mail.") String email, @NotBlank(message = "Внеси лозинка.") @Size(max = 72) String password) {}
    record Profile(@NotBlank(message = "Внеси име и презиме.") @Size(max = 120) String name, @Size(max = 30) String phone, String size, @Size(max = 200) String address, @Size(max = 80) String city) {}

    private final UserRepository users;
    private final OrderRepository orders;
    private final DiscountRepository discounts;
    private final CartService carts;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final CurrentBuyer current;

    @PostMapping("/auth/register") @ResponseStatus(HttpStatus.CREATED)
    UserView register(@Valid @RequestBody Register b, HttpServletRequest req, HttpServletResponse res) {
        if (users.findByEmailIgnoreCase(b.email().trim()).isPresent()) throw ShopException.conflict("Овој e-mail веќе постои. Најави се.");
        var u = new User();
        u.setName(b.name().trim());
        u.setEmail(b.email().trim().toLowerCase());
        u.setPasswordHash(passwords.encode(b.password()));
        u.setRole(Role.BUYER);
        u.setSize(size(b.size()));
        u.setConsent(true);
        u.setConsentAt(Instant.now());
        u.setSource(UserSource.WEB);
        users.saveAndFlush(u);
        return logIn(u, req, res);
    }

    @PostMapping("/auth/login") UserView login(@Valid @RequestBody Login b, HttpServletRequest req, HttpServletResponse res) {
        var u = users.findByEmailIgnoreCase(b.email().trim()).filter(x -> x.getPasswordHash() != null && passwords.matches(b.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ShopException(HttpStatus.UNAUTHORIZED, "Погрешен e-mail или лозинка."));
        return logIn(u, req, res);
    }

    @PostMapping("/auth/logout") @ResponseStatus(HttpStatus.NO_CONTENT) void logout(HttpServletResponse res) {
        current.set(res, SecurityConfig.AUTH_COOKIE, "", Duration.ZERO);
        current.set(res, CurrentBuyer.CART_COOKIE, "", Duration.ZERO);
    }

    @GetMapping("/auth/me") Map<String, Object> me() {
        var out = new HashMap<String, Object>();
        out.put("user", CurrentBuyer.userId() == null ? null : users.findById(CurrentBuyer.userId()).map(UserView::of).orElse(null));
        return out;
    }

    @PutMapping("/profile") UserView update(@Valid @RequestBody Profile b) {
        var u = me(CurrentBuyer.userId());
        u.setName(b.name().trim()); u.setPhone(b.phone()); u.setSize(size(b.size())); u.setAddress(b.address()); u.setCity(b.city());
        return UserView.of(u);
    }

    @GetMapping("/profile") Map<String, Object> profile() {
        var u = me(CurrentBuyer.userId());
        return Map.of("user", UserView.of(u), "orders", orders.findByUserIdOrderByCreatedAtDesc(u.getId()).stream().map(OrderView::of).toList(),
                "codes", discounts.findByUserIdOrderById(u.getId()).stream()
                        .filter(d -> !orders.existsByDiscountIdAndStatusNot(d.getId(), OrderStatus.CANCELLED)).map(DiscountView::of).toList());
    }

    private User me(Long id) { return users.findById(id).orElseThrow(() -> new ShopException(HttpStatus.UNAUTHORIZED, "Прво најави се.")); }

    private static String size(String s) {
        if (s == null || s.isBlank()) return null;
        if (!Sizes.BUYER.contains(s)) throw ShopException.invalid("Непозната големина.");
        return s;
    }

    private UserView logIn(User u, HttpServletRequest req, HttpServletResponse res) {
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().subject(u.getId().toString()).claim("role", u.getRole().name()).issuedAt(now).expiresAt(now.plus(LOGIN)).build();
        current.set(res, SecurityConfig.AUTH_COOKIE, jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue(), LOGIN);
        var session = current.sessionId(req);
        if (session != null) carts.moveGuestCart(session, u.getId());
        return UserView.of(u);
    }
}
