package mk.onlinegarage.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity @Table(name = "shipments") @Getter @Setter @NoArgsConstructor
public class Shipment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String courier;
    private String trackingNumber;
    @Enumerated(EnumType.STRING) private ShipmentStatus status;
    private int attempts;
    private int cashToCollect;
    private Instant createdAt;
    private Instant deliveredAt;
    @OneToOne(fetch = FetchType.LAZY) private Order order;
}
