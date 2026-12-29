package mk.onlinegarage.repo;

import jakarta.persistence.LockModeType;
import java.util.*;
import mk.onlinegarage.model.*;
import org.springframework.data.jpa.repository.*;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Order> findBySourceOrderByIdDesc(OrderSource source);
    boolean existsByDiscountIdAndStatusNot(Long discountId, OrderStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = ?1")
    Optional<Order> lockById(Long id);
}
