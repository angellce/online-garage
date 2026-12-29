package mk.onlinegarage.service;

import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import mk.onlinegarage.config.AppProperties;
import mk.onlinegarage.model.*;
import mk.onlinegarage.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class OrderService {
    public record Recipient(String name, String phone, String email, String address, String city) {}

    private final CartService cartService;
    private final PieceRepository pieces;
    private final OrderRepository orders;
    private final DiscountService discounts;
    private final CardGateway cpay;
    private final DeliveryService delivery;
    private final NotificationService notifications;

    @Transactional
    public Order place(Buyer buyer, Recipient to, PaymentMethod method, String cardToken, String code) {
        var cart = cartService.lock(buyer).filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> ShopException.conflict("Кошничката е празна."));
        if (!cart.getExpiresAt().isAfter(Instant.now()))
            throw ShopException.conflict("Времето за резервација истече. Додај ги парчињата повторно.");
        pieces.lockAllById(cart.getItems().stream().map(i -> i.getPiece().getId()).toList());

        int itemsTotal = cart.getItems().stream().mapToInt(i -> i.getPiece().getPrice()).sum();
        var discount = code == null || code.isBlank() ? null : discounts.check(code, buyer, itemsTotal);
        var order = new Order();
        order.setUserId(buyer.userId());
        order.setDiscount(discount);
        order.setCreatedAt(Instant.now());
        order.setItemsTotal(itemsTotal);
        order.setDiscountAmount(discount == null ? 0 : discount.amountFor(itemsTotal));
        order.setDeliveryPrice(cartService.deliveryPrice(itemsTotal));
        order.setTotal(itemsTotal - order.getDiscountAmount() + order.getDeliveryPrice());
        order.setPaymentMethod(method);
        order.setRecipientName(to.name().trim());
        order.setRecipientEmail(to.email().trim().toLowerCase());
        order.setPhone(to.phone().trim());
        order.setDeliveryAddress(to.address().trim() + ", " + to.city().trim());
        order.setSource(OrderSource.WEB);

        var payment = new Payment();
        payment.setOrder(order);
        payment.setAmount(order.getTotal());
        payment.setMethod(method);
        payment.setCreatedAt(Instant.now());
        if (method == PaymentMethod.CARD) {
            var result = cpay.authorize(order.getTotal(), cardToken);
            if (!result.approved()) throw new ShopException(org.springframework.http.HttpStatus.PAYMENT_REQUIRED, "Картичката е одбиена. Пробај повторно или избери плаќање во готово.");
            payment.setStatus(PaymentStatus.APPROVED);
            payment.setCpayTransactionId(result.transactionId());
            order.setStatus(OrderStatus.PAID);
        } else {
            payment.setStatus(PaymentStatus.PENDING);
            order.setStatus(OrderStatus.CONFIRMED);
        }
        order.setPayment(payment);
        for (var i : cart.getItems()) {
            i.getPiece().markSold();
            var item = new OrderItem();
            item.setOrder(order);
            item.setPiece(i.getPiece());
            item.setPrice(i.getPiece().getPrice());
            item.setFromRecommendation(i.isFromRecommendation());
            order.getItems().add(item);
        }
        cart.getItems().clear();
        orders.saveAndFlush(order);
        delivery.createShipment(order);
        notifications.send(order, "потврда");
        return order;
    }

    @Transactional(readOnly = true)
    public Order find(long id, String email) {
        return orders.findById(id).filter(o -> o.getRecipientEmail().equalsIgnoreCase(email.trim()))
                .orElseThrow(() -> ShopException.notFound("Нема нарачка со тој број и e-mail."));
    }

    @Transactional
    public Order cancel(long id, String email) {
        find(id, email);
        return delivery.move(id, ShipmentStatus.CANCELLED);
    }
}
