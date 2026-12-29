package mk.onlinegarage.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity @Table(name = "pieces") @Getter @Setter @NoArgsConstructor
public class Piece {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String title;
    private String description;
    @Enumerated(EnumType.STRING) private Category category;
    private String size;
    private int price;
    private String itemCondition;
    @Enumerated(EnumType.STRING) private PieceStatus status;
    private String imageUrl;
    private String instagramPostId;

    public void reserve() { status = PieceStatus.RESERVED; }
    public void release() { status = PieceStatus.AVAILABLE; }
    public void markSold() { status = PieceStatus.SOLD; }
}
