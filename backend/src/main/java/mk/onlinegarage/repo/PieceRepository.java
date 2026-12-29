package mk.onlinegarage.repo;

import jakarta.persistence.LockModeType;
import java.util.*;
import mk.onlinegarage.model.*;
import org.springframework.data.jpa.repository.*;

public interface PieceRepository extends JpaRepository<Piece, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Piece p where p.id in ?1 order by p.id")
    List<Piece> lockAllById(Collection<Long> ids);

    List<Piece> findByStatusOrderByIdDesc(PieceStatus status);
    List<Piece> findAllByOrderByIdDesc();

    @Query("select p from Piece p where p.status = mk.onlinegarage.model.PieceStatus.AVAILABLE "
         + "and p.size in :sizes and p.category not in :inCart order by p.id")
    List<Piece> recommend(Collection<String> sizes, Collection<Category> inCart);

    @Query("select distinct i.piece.size from OrderItem i where i.order.userId = ?1 "
         + "and i.order.status <> mk.onlinegarage.model.OrderStatus.CANCELLED")
    List<String> sizesBoughtBy(Long userId);
}
