package mk.onlinegarage.service;

import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import mk.onlinegarage.config.AppProperties;
import mk.onlinegarage.model.*;
import mk.onlinegarage.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class RecommendationService {
    private static final int MAX = 3;
    private final PieceRepository pieces;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public List<Piece> recommend(Cart cart, Buyer buyer) {
        if (cart == null || cart.getItems().isEmpty()) return List.of();
        var sizes = new HashSet<String>();
        if (buyer.loggedIn()) {
            users.findById(buyer.userId()).map(User::getSize).ifPresent(sizes::add);
            pieces.sizesBoughtBy(buyer.userId()).forEach(label -> sizes.addAll(Sizes.buyerSizes(label)));
        }
        if (sizes.isEmpty()) cart.getItems().forEach(i -> sizes.addAll(Sizes.buyerSizes(i.getPiece().getSize())));
        var used = EnumSet.noneOf(Category.class);
        for (var item : cart.getItems()) used.add(item.getPiece().getCategory());
        return pieces.recommend(Sizes.labelsFor(sizes), Set.copyOf(used)).stream().filter(p -> used.add(p.getCategory())).limit(MAX).toList();
    }
}
