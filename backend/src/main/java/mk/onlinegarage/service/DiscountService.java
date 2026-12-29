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
public class DiscountService {
    private final DiscountRepository discounts;
    private final OrderRepository orders;

    @Transactional
    public Discount check(String code, Buyer buyer, int itemsTotal) {
        var found = discounts.findByCodeIgnoreCase(code.trim()).orElseThrow(() -> ShopException.invalid("Овој код не постои."));
        var d = discounts.lockById(found.getId()).orElseThrow();
        var today = LocalDate.now();
        if (d.getUserId() != null && !buyer.loggedIn()) throw ShopException.invalid("Најави се за да го искористиш својот личен код.");
        if (d.getUserId() != null && !d.getUserId().equals(buyer.userId())) throw ShopException.invalid("Овој код е личен и припаѓа на друг купувач.");
        if (!d.isActive() || today.isBefore(d.getValidFrom()) || today.isAfter(d.getValidTo())) throw ShopException.invalid("Кодот не е активен или е истечен.");
        if (d.getType() == DiscountType.LOYALTY && orders.existsByDiscountIdAndStatusNot(d.getId(), OrderStatus.CANCELLED))
            throw ShopException.invalid("Кодот е веќе искористен.");
        if (itemsTotal < d.getMinAmount()) throw ShopException.invalid("Кодот важи за нарачка од најмалку " + d.getMinAmount() + " ден.");
        return d;
    }
}
