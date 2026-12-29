package mk.onlinegarage.repo;

import jakarta.persistence.LockModeType;
import java.util.*;
import mk.onlinegarage.model.*;
import org.springframework.data.jpa.repository.*;

public interface DiscountRepository extends JpaRepository<Discount, Long> {
    Optional<Discount> findByCodeIgnoreCase(String code);
    List<Discount> findByUserIdOrderById(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Discount d where d.id = ?1")
    Optional<Discount> lockById(Long id);
}
