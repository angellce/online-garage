package mk.onlinegarage.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity @Table(name = "carts") @Getter @Setter @NoArgsConstructor
public class Cart {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long userId;
    private String sessionId;
    private Instant createdAt;
    private Instant expiresAt;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("addedAt")
    private List<CartItem> items = new ArrayList<>();
}
