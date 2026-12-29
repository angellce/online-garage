package mk.onlinegarage.service;

import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import mk.onlinegarage.config.AppProperties;
import mk.onlinegarage.model.*;
import mk.onlinegarage.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static mk.onlinegarage.model.ShipmentStatus.*;

@Service @RequiredArgsConstructor
public class DeliveryService {
    private static final int MAX_ATTEMPTS = 2;
    private final OrderRepository orders;
    private final PieceRepository pieces;
    private final NotificationService notifications;

    @Transactional
    public void createShipment(Order order) {
        var s = new Shipment();
        s.setOrder(order);
        s.setCourier("Демо курир");
        s.setTrackingNumber("MK%09d".formatted(order.getId()));
        s.setStatus(CREATED);
        s.setCashToCollect(order.getPaymentMethod() == PaymentMethod.CASH ? order.getTotal() : 0);
        s.setCreatedAt(Instant.now());
        order.setShipment(s);
        orders.flush();
    }

    public static Set<ShipmentStatus> next(Shipment s) {
        return switch (s.getStatus()) {
            case CREATED -> EnumSet.of(PICKED_UP, CANCELLED);
            case PICKED_UP -> EnumSet.of(IN_TRANSIT);
            case IN_TRANSIT -> EnumSet.of(OUT_FOR_DELIVERY);
            case OUT_FOR_DELIVERY -> EnumSet.of(ShipmentStatus.DELIVERED, FAILED_ATTEMPT);
            case FAILED_ATTEMPT -> EnumSet.of(s.getAttempts() < MAX_ATTEMPTS ? OUT_FOR_DELIVERY : RETURNING);
            case RETURNING -> EnumSet.of(RETURNED);
            case DELIVERED, RETURNED, CANCELLED -> EnumSet.noneOf(ShipmentStatus.class);
        };
    }

    @Transactional
    public Order move(long orderId, ShipmentStatus to) {
        var order = orders.lockById(orderId).orElseThrow(() -> ShopException.notFound("Нарачката не постои."));
        var s = order.getShipment();
        if (s == null || !next(s).contains(to)) throw ShopException.conflict(to == CANCELLED
                ? "Нарачката не може да се откаже, бидејќи пратката е веќе преземена." : "Овој премин не е дозволен.");
        s.setStatus(to);
        switch (to) {
            case PICKED_UP -> { order.setStatus(OrderStatus.SHIPPED); notifications.send(order, "испратена"); }
            case OUT_FOR_DELIVERY -> notifications.send(order, "денес на достава");
            case FAILED_ATTEMPT -> { s.setAttempts(s.getAttempts() + 1); notifications.send(order, "неуспешен обид"); }
            case DELIVERED -> {
                order.setStatus(OrderStatus.DELIVERED);
                s.setDeliveredAt(Instant.now());
                if (order.getPaymentMethod() == PaymentMethod.CASH) order.getPayment().setStatus(PaymentStatus.COLLECTED);
                notifications.send(order, "доставено");
            }
            case RETURNED -> { order.setStatus(OrderStatus.RETURNED); freePieces(order); notifications.send(order, "вратено"); }
            case CANCELLED -> { order.setStatus(OrderStatus.CANCELLED); freePieces(order); notifications.send(order, "откажано"); }
            default -> { }
        }
        return order;
    }

    private void freePieces(Order order) {
        pieces.lockAllById(order.getItems().stream().map(i -> i.getPiece().getId()).toList()).forEach(Piece::release);
    }
}
