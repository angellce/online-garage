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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api") @RequiredArgsConstructor @Transactional
public class ShopController {
    record AddItem(@NotNull Long pieceId) {}
    record Code(@NotBlank(message = "Внеси код.") @Size(max = 30) String code) {}
    record Checkout(@NotBlank(message = "Внеси име и презиме.") @Size(max = 120) String name,
                    @NotBlank(message = "Внеси телефон.") @Pattern(regexp = "[+0-9 /-]{6,30}", message = "Телефонот не е исправен.") String phone,
                    @NotBlank(message = "Внеси e-mail.") @Email(message = "E-mail адресата не е исправна.") @Size(max = 160) String email,
                    @NotBlank(message = "Внеси адреса.") @Size(max = 200) String address,
                    @NotBlank(message = "Внеси град.") @Size(max = 80) String city,
                    @NotNull(message = "Избери начин на плаќање.") PaymentMethod method, String cardToken, @Size(max = 30) String code) {}
    record Track(@NotNull(message = "Внеси број на нарачка.") Long orderId, @NotBlank(message = "Внеси e-mail.") String email) {}
    record Mail(@NotBlank String email) {}

    private final PieceRepository pieces;
    private final CartService carts;
    private final RecommendationService recommendations;
    private final DiscountService discounts;
    private final OrderService orders;
    private final CurrentBuyer current;
    private final AppProperties app;

    @GetMapping("/health") Map<String, String> health() { return Map.of("status", "ok"); }

    @GetMapping("/pieces") List<PieceView> catalog() {
        carts.releaseExpired();
        return pieces.findAllByOrderByIdDesc().stream().filter(p -> p.getStatus() != PieceStatus.SOLD).map(PieceView::of).toList();
    }

    @GetMapping("/pieces/{id}") PieceView piece(@PathVariable long id) {
        carts.releaseExpired();
        return pieces.findById(id).map(PieceView::of).orElseThrow(() -> ShopException.notFound("Парчето не постои."));
    }

    @GetMapping("/cart") CartView cart(HttpServletRequest req, HttpServletResponse res) { return view(current.get(req, res)); }

    @PostMapping("/cart/items") CartView add(@Valid @RequestBody AddItem body, HttpServletRequest req, HttpServletResponse res) {
        var buyer = current.get(req, res);
        boolean recommended = carts.find(buyer).map(c -> recommendations.recommend(c, buyer)).orElse(List.of()).stream().anyMatch(p -> p.getId().equals(body.pieceId()));
        carts.add(buyer, body.pieceId(), recommended);
        return view(buyer);
    }

    @DeleteMapping("/cart/items/{pieceId}") CartView remove(@PathVariable long pieceId, HttpServletRequest req, HttpServletResponse res) {
        var buyer = current.get(req, res);
        carts.remove(buyer, pieceId);
        return view(buyer);
    }

    @PostMapping("/cart/discount") Map<String, Object> discount(@Valid @RequestBody Code body, HttpServletRequest req, HttpServletResponse res) {
        var buyer = current.get(req, res);
        int total = view(buyer).itemsTotal();
        var d = discounts.check(body.code(), buyer, total);
        return Map.of("code", d.getCode(), "amount", d.amountFor(total));
    }

    @PostMapping("/orders") @ResponseStatus(HttpStatus.CREATED) OrderView order(@Valid @RequestBody Checkout b, HttpServletRequest req, HttpServletResponse res) {
        return OrderView.of(orders.place(current.get(req, res), new OrderService.Recipient(b.name(), b.phone(), b.email(), b.address(), b.city()), b.method(), b.cardToken(), b.code()));
    }

    @PostMapping("/track") OrderView track(@Valid @RequestBody Track b) { return OrderView.of(orders.find(b.orderId(), b.email())); }
    @PostMapping("/orders/{id}/cancel") OrderView cancel(@PathVariable long id, @Valid @RequestBody Mail b) { return OrderView.of(orders.cancel(id, b.email())); }

    private CartView view(Buyer buyer) {
        var cart = carts.find(buyer).filter(c -> !c.getItems().isEmpty()).orElse(null);
        if (cart == null) return new CartView(List.of(), null, 0, 0, 0, app.freeDeliveryFrom(), List.of());
        int items = cart.getItems().stream().mapToInt(i -> i.getPiece().getPrice()).sum();
        int delivery = carts.deliveryPrice(items);
        return new CartView(cart.getItems().stream().map(i -> PieceView.of(i.getPiece())).toList(), Duration.between(Instant.now(), cart.getExpiresAt()).toSeconds(),
                items, delivery, items + delivery, Math.max(0, app.freeDeliveryFrom() - items), recommendations.recommend(cart, buyer).stream().map(PieceView::of).toList());
    }
}
