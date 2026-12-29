package mk.onlinegarage.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity @Table(name = "payments") @Getter @Setter @NoArgsConstructor
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private int amount;
    @Enumerated(EnumType.STRING) private PaymentMethod method;
    @Enumerated(EnumType.STRING) private PaymentStatus status;
    private String cpayTransactionId;
    private Instant createdAt;
    @OneToOne(fetch = FetchType.LAZY) private Order order;
}
