package mk.onlinegarage.repo;

import jakarta.persistence.LockModeType;
import java.util.*;
import mk.onlinegarage.model.*;
import org.springframework.data.jpa.repository.*;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
}
