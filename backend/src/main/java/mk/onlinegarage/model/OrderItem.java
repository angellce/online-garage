package mk.onlinegarage.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity @Table(name = "order_items") @Getter @Setter @NoArgsConstructor
public class OrderItem {
    @EmbeddedId private Key id = new Key();
    @ManyToOne(fetch = FetchType.LAZY) @MapsId("orderId") private Order order;
    @ManyToOne @MapsId("pieceId") private Piece piece;

    @Embeddable @Data public static class Key implements java.io.Serializable { private Long orderId; private Long pieceId; }

    private int price;
    private boolean fromRecommendation;
}
