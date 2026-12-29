package mk.onlinegarage.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity @Table(name = "orders") @Getter @Setter @NoArgsConstructor
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long userId;
    private Instant createdAt;
    @Enumerated(EnumType.STRING) private OrderStatus status;
    private int itemsTotal;
    private int discountAmount;
    private int deliveryPrice;
    private int total;
    @Enumerated(EnumType.STRING) private PaymentMethod paymentMethod;
    private String recipientName;
    private String recipientEmail;
    private String phone;
    private String deliveryAddress;
    @Enumerated(EnumType.STRING) private OrderSource source;
    @ManyToOne private Discount discount;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL) private List<OrderItem> items = new ArrayList<>();
    @OneToOne(mappedBy = "order", cascade = CascadeType.ALL) private Payment payment;
    @OneToOne(mappedBy = "order", cascade = CascadeType.ALL) private Shipment shipment;
}
