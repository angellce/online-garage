package mk.onlinegarage.web;

import java.time.*;
import java.util.*;
import mk.onlinegarage.model.*;
import mk.onlinegarage.service.DeliveryService;

final class Views {
    record PieceView(Long id, String title, String description, Category category, String size, int price, String condition, PieceStatus status, String imageUrl) {
        static PieceView of(Piece p) { return new PieceView(p.getId(), p.getTitle(), p.getDescription(), p.getCategory(), p.getSize(), p.getPrice(), p.getItemCondition(), p.getStatus(), p.getImageUrl()); }
    }
    record CartView(List<PieceView> items, Long secondsLeft, int itemsTotal, int deliveryPrice, int total, int missingForFreeDelivery, List<PieceView> recommendations) {}
    record UserView(String name, String email, Role role, String phone, String size, String address, String city) {
        static UserView of(User u) { return new UserView(u.getName(), u.getEmail(), u.getRole(), u.getPhone(), u.getSize(), u.getAddress(), u.getCity()); }
    }
    record OrderItemView(PieceView piece, int price, boolean fromRecommendation) {}
    record ShipmentView(String courier, String trackingNumber, ShipmentStatus status, int attempts, int cashToCollect, Set<ShipmentStatus> next) {}
    record OrderView(Long id, Instant createdAt, OrderStatus status, List<OrderItemView> items, int itemsTotal, int discountAmount, int deliveryPrice, int total,
                     PaymentMethod paymentMethod, PaymentStatus paymentStatus, String recipientName, String recipientEmail, String phone, String deliveryAddress, ShipmentView shipment) {
        static OrderView of(Order o) {
            var s = o.getShipment();
            return new OrderView(o.getId(), o.getCreatedAt(), o.getStatus(),
                    o.getItems().stream().map(i -> new OrderItemView(PieceView.of(i.getPiece()), i.getPrice(), i.isFromRecommendation())).toList(),
                    o.getItemsTotal(), o.getDiscountAmount(), o.getDeliveryPrice(), o.getTotal(), o.getPaymentMethod(), o.getPayment().getStatus(),
                    o.getRecipientName(), o.getRecipientEmail(), o.getPhone(), o.getDeliveryAddress(),
                    s == null ? null : new ShipmentView(s.getCourier(), s.getTrackingNumber(), s.getStatus(), s.getAttempts(), s.getCashToCollect(), DeliveryService.next(s)));
        }
    }
    record DiscountView(Long id, String code, DiscountType type, int value, int minAmount, LocalDate validFrom, LocalDate validTo, boolean active, boolean personal) {
        static DiscountView of(Discount d) { return new DiscountView(d.getId(), d.getCode(), d.getType(), d.getValue(), d.getMinAmount(), d.getValidFrom(), d.getValidTo(), d.isActive(), d.getUserId() != null); }
    }
    private Views() {}
}
