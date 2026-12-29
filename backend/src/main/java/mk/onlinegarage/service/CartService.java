package mk.onlinegarage.service;

import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import mk.onlinegarage.config.AppProperties;
import mk.onlinegarage.model.*;
import mk.onlinegarage.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

@Service @RequiredArgsConstructor
public class CartService {
    private final CartRepository carts;
    private final PieceRepository pieces;
    private final AppProperties app;

    @Scheduled(fixedDelay = 30_000) @Transactional
    public void releaseExpired() { carts.releaseExpired(); }

    @Transactional
    public Optional<Cart> find(Buyer buyer) {
        carts.releaseExpired();
        var cart = lock(buyer);
        cart.ifPresent(c -> c.getItems().forEach(i -> i.getPiece().getTitle()));
        return cart;
    }

    @Transactional
    public Cart add(Buyer buyer, long pieceId, boolean fromRecommendation) {
        carts.releaseExpired();
        var now = Instant.now();
        var cart = lock(buyer).orElseGet(() -> {
            var c = new Cart();
            if (buyer.loggedIn()) c.setUserId(buyer.userId()); else c.setSessionId(buyer.sessionId());
            c.setCreatedAt(now);
            c.setExpiresAt(now);
            return carts.saveAndFlush(c);
        });
        var piece = pieces.lockAllById(List.of(pieceId)).stream().findFirst().orElseThrow(() -> ShopException.notFound("Парчето не постои."));
        if (cart.getItems().stream().anyMatch(i -> i.getPiece().getId().equals(pieceId))) return cart;
        if (piece.getStatus() == PieceStatus.SOLD) throw ShopException.conflict("Парчето е веќе продадено.");
        if (piece.getStatus() == PieceStatus.RESERVED) throw ShopException.conflict("Некој друг го резервираше парчето. Пробај повторно за 15 минути.");
        piece.reserve();
        var item = new CartItem();
        item.setCart(cart);
        item.setPiece(piece);
        item.setAddedAt(now);
        item.setFromRecommendation(fromRecommendation);
        cart.getItems().add(item);
        cart.setExpiresAt(now.plus(Duration.ofMinutes(app.reservationMinutes())));
        return cart;
    }

    @Transactional
    public void remove(Buyer buyer, long pieceId) {
        lock(buyer).ifPresent(cart -> cart.getItems().removeIf(i -> {
            if (!i.getPiece().getId().equals(pieceId)) return false;
            pieces.lockAllById(List.of(pieceId)).forEach(Piece::release);
            return true;
        }));
    }

    @Transactional
    public void moveGuestCart(String sessionId, long userId) {
        carts.releaseExpired();
        var guest = carts.lockBySessionId(sessionId).orElse(null);
        if (guest == null || guest.getItems().isEmpty()) return;
        var own = carts.lockByUserId(userId).orElse(null);
        if (own == null) { guest.setUserId(userId); guest.setSessionId(null); return; }
        record Moved(Piece piece, Instant at, boolean rec) {}
        var moved = guest.getItems().stream().map(i -> new Moved(i.getPiece(), i.getAddedAt(), i.isFromRecommendation())).toList();
        guest.getItems().clear();
        carts.saveAndFlush(guest);
        for (var m : moved) {
            var item = new CartItem();
            item.setCart(own); item.setPiece(m.piece()); item.setAddedAt(m.at()); item.setFromRecommendation(m.rec());
            own.getItems().add(item);
        }
        if (guest.getExpiresAt().isAfter(own.getExpiresAt())) own.setExpiresAt(guest.getExpiresAt());
    }

    Optional<Cart> lock(Buyer buyer) {
        return buyer.loggedIn() ? carts.lockByUserId(buyer.userId()) : carts.lockBySessionId(buyer.sessionId());
    }

    public int deliveryPrice(int itemsTotal) { return itemsTotal >= app.freeDeliveryFrom() ? 0 : app.deliveryPrice(); }
}
