package mk.onlinegarage.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity @Table(name = "discounts") @Getter @Setter @NoArgsConstructor
public class Discount {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private Long userId;
    private String code;
    @Enumerated(EnumType.STRING) private DiscountType type;
    private int value;
    private int minAmount;
    private LocalDate validFrom;
    private LocalDate validTo;
    private boolean active;

    public int amountFor(int itemsTotal) {
        return Math.min(itemsTotal, type == DiscountType.AMOUNT ? value : itemsTotal * value / 100);
    }
}
