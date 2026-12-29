package mk.onlinegarage.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity @Table(name = "cart_items") @Getter @Setter @NoArgsConstructor
public class CartItem {
    @EmbeddedId private Key id = new Key();
    @ManyToOne(fetch = FetchType.LAZY) @MapsId("cartId") private Cart cart;
    @ManyToOne @MapsId("pieceId") private Piece piece;

    @Embeddable @Data public static class Key implements java.io.Serializable { private Long cartId; private Long pieceId; }

    private Instant addedAt;
    private boolean fromRecommendation;
}
