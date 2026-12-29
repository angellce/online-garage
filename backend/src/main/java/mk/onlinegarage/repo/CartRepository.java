package mk.onlinegarage.repo;

import jakarta.persistence.LockModeType;
import java.util.*;
import mk.onlinegarage.model.*;
import org.springframework.data.jpa.repository.*;

public interface CartRepository extends JpaRepository<Cart, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.userId = ?1")
    Optional<Cart> lockByUserId(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.sessionId = ?1")
    Optional<Cart> lockBySessionId(String sessionId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
        WITH expired AS (SELECT id FROM carts WHERE expires_at <= now() FOR UPDATE SKIP LOCKED),
             freed AS (DELETE FROM cart_items WHERE cart_id IN (SELECT id FROM expired) RETURNING piece_id)
        UPDATE pieces SET status = 'AVAILABLE' WHERE status = 'RESERVED' AND id IN (SELECT piece_id FROM freed)""")
    int releaseExpired();
}
