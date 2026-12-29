package mk.onlinegarage.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity @Table(name = "users") @Getter @Setter @NoArgsConstructor
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String name;
    private String email;
    private String passwordHash;
    private String oauthProvider;
    @Enumerated(EnumType.STRING) private Role role;
    private String phone;
    private String size;
    private String address;
    private String city;
    private boolean consent;
    private Instant consentAt;
    @Enumerated(EnumType.STRING) private UserSource source;
    private String instagramProfile;
}
