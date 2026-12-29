package mk.onlinegarage.web;

import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import mk.onlinegarage.config.*;
import mk.onlinegarage.model.*;
import mk.onlinegarage.repo.*;
import mk.onlinegarage.service.*;
import mk.onlinegarage.web.Views.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin") @RequiredArgsConstructor @Transactional
public class AdminController {
    record NewPiece(@NotBlank(message = "Внеси наслов.") @Size(max = 120) String title, @Size(max = 1000) String description, @NotNull(message = "Избери категорија.") Category category,
                    @NotBlank(message = "Без големина парчето не може да се објави.") String size, @Min(value = 1, message = "Внеси цена.") @Max(100000) int price,
                    @NotBlank(message = "Внеси состојба.") @Size(max = 60) String condition,
                    @NotBlank(message = "Без слика парчето не може да се објави.") @Size(max = 400) @Pattern(regexp = "(/pieces/|https://).*", message = "Сликата треба да почнува со https://") String imageUrl) {}
    record Price(@Min(value = 1, message = "Внеси цена.") @Max(100000) int price) {}
    record Move(@NotNull ShipmentStatus status) {}
    record NewDiscount(@NotBlank(message = "Внеси код.") @Pattern(regexp = "[A-Za-z0-9]{3,30}", message = "Кодот може да има само латинични букви и бројки.") String code,
                       @NotNull DiscountType type, @Min(1) int value, @Min(0) int minAmount, @NotNull LocalDate validFrom, @NotNull LocalDate validTo) {}

    private final PieceRepository pieces;
    private final OrderRepository orders;
    private final DiscountRepository discounts;
    private final DeliveryService delivery;
    private final ReportService reports;
    private final DemoDataService demo;
    private final CartService carts;

    @GetMapping("/pieces") List<PieceView> pieces() { carts.releaseExpired(); return pieces.findAllByOrderByIdDesc().stream().map(PieceView::of).toList(); }

    @PostMapping("/pieces") @ResponseStatus(HttpStatus.CREATED) PieceView addPiece(@Valid @RequestBody NewPiece b) {
        if (!Sizes.ALL_LABELS.contains(b.size())) throw ShopException.invalid("Непозната големина.");
        var p = new Piece();
        p.setTitle(b.title().trim()); p.setDescription(b.description()); p.setCategory(b.category()); p.setSize(b.size()); p.setPrice(b.price());
        p.setItemCondition(b.condition().trim()); p.setImageUrl(b.imageUrl().trim()); p.setStatus(PieceStatus.AVAILABLE);
        return PieceView.of(pieces.save(p));
    }

    @PutMapping("/pieces/{id}/price") PieceView price(@PathVariable long id, @Valid @RequestBody Price b) {
        carts.releaseExpired();
        var p = pieces.lockAllById(List.of(id)).stream().findFirst().orElseThrow(() -> ShopException.notFound("Парчето не постои."));
        if (p.getStatus() != PieceStatus.AVAILABLE) throw ShopException.conflict("Цената може да се смени само на достапно парче.");
        p.setPrice(b.price());
        return PieceView.of(p);
    }

    @GetMapping("/orders") List<OrderView> orders() { return orders.findBySourceOrderByIdDesc(OrderSource.WEB).stream().map(OrderView::of).toList(); }
    @PutMapping("/orders/{id}/shipment") OrderView move(@PathVariable long id, @Valid @RequestBody Move b) { return OrderView.of(delivery.move(id, b.status())); }

    @GetMapping("/discounts") List<DiscountView> discounts() { return discounts.findAll().stream().map(DiscountView::of).toList(); }
    @PostMapping("/discounts") @ResponseStatus(HttpStatus.CREATED) DiscountView addDiscount(@Valid @RequestBody NewDiscount b) {
        if (b.type() != DiscountType.AMOUNT && b.value() > 100) throw ShopException.invalid("Процентот не може да биде над 100.");
        if (b.validTo().isBefore(b.validFrom())) throw ShopException.invalid("Крајниот датум е пред почетниот.");
        if (discounts.findByCodeIgnoreCase(b.code()).isPresent()) throw ShopException.conflict("Тој код веќе постои.");
        var d = new Discount();
        d.setCode(b.code().toUpperCase()); d.setType(b.type()); d.setValue(b.value()); d.setMinAmount(b.minAmount()); d.setValidFrom(b.validFrom()); d.setValidTo(b.validTo()); d.setActive(true);
        return DiscountView.of(discounts.save(d));
    }

    @GetMapping("/reports") Map<String, Object> reports(@RequestParam LocalDate from, @RequestParam LocalDate to) { return reports.all(from, to); }
    @PostMapping("/reset") @ResponseStatus(HttpStatus.NO_CONTENT) void reset() { demo.reset(); }
}
