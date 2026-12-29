package mk.onlinegarage.service;

import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import mk.onlinegarage.config.AppProperties;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class DemoDataService {
    private final JdbcTemplate db;
    private final PasswordEncoder passwords;
    private final AppProperties app;

    @EventListener(ApplicationReadyEvent.class) @Transactional
    public void seedIfEmpty() {
        if (Boolean.FALSE.equals(db.queryForObject("SELECT EXISTS (SELECT 1 FROM users)", Boolean.class))) seed();
    }

    @Transactional
    public void reset() {
        db.execute("TRUNCATE shipments, payments, order_items, orders, discounts, cart_items, carts, pieces, users RESTART IDENTITY");
        seed();
    }

    private void seed() {
        String buyerHash = passwords.encode(app.demoBuyerPassword());
        db.update("INSERT INTO users(name,email,password_hash,role,source) VALUES (?,?,?,'MANAGER','WEB')",
                "Ангела Цветковска", "admin@onlinegarage.example", passwords.encode(app.adminPassword()));
        addBuyer("Марија Петрова", "marija@example.com", buyerHash, "M", "m_demo");
        String[] names = {"Елена Демо", "Ивана Демо", "Сара Демо", "Ана Демо", "Теодора Демо", "Бојана Демо", "Мила Демо", "Јана Демо", "Дарија Демо"};
        String[] sizes = {"S", "M", "L"};
        for (int i = 0; i < names.length; i++) addBuyer(names[i], "kupuvac" + (i + 1) + "@example.com", null, sizes[i % 3], "demo_" + (i + 1));

        addPiece("Црн блејзер", "Црн блејзер со рачно шиен детал.", "JACKET", "M", 400, "Многу добра состојба", "blazer", "AVAILABLE");
        addPiece("Зелени панталони", "Удобни широки панталони со ластик во половината.", "TROUSERS", "UNI", 300, "Многу добра состојба", "pants", "AVAILABLE");
        addPiece("Плетен џемпер", "Винтиџ плетен џемпер со крагна и копчиња.", "SWEATER", "M", 350, "Добра состојба", "sweater", "AVAILABLE");
        addPiece("Маслинеста чанта", "Мала чанта за на рамо со винтиџ изглед.", "BAG", "UNI", 250, "Многу добра состојба", "bag", "AVAILABLE");
        addPiece("Кожен елек", "Елек со кожени делови и метални копчиња.", "VEST", "M-L", 400, "Добра состојба", "leather-vest", "AVAILABLE");
        addPiece("Розова шорц-сукња", "Шорц-сукња со преклоп и алка.", "SKIRT", "34", 400, "Многу добра состојба", "skort", "AVAILABLE");
        addPiece("Сиво палто", "Винтиџ палто со две копчиња.", "COAT", "36", 600, "Добра состојба", "coat", "AVAILABLE");
        long bodysuit = addPiece("Црвено боди", "Црвено боди со тенки прерамки.", "BODYSUIT", "S", 300, "Многу добра состојба", "bodysuit", "AVAILABLE");
        addPiece("Металик блејзер", "Винтиџ блејзер со металик сјај. На етикетата пишува 44, а одговара за M-L.", "JACKET", "M-L", 500, "Добра состојба", "metallic-blazer", "AVAILABLE");

        int[] dmPrices = {400, 350, 450, 300, 500, 400, 350, 450, 400, 350, 450, 400};
        long[] dmBuyers = {2, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 4};
        String[] dmSizes = {"M", "M", "S", "M", "L", "S", "M", "L", "S", "M", "L", "M"};
        for (int i = 0; i < dmPrices.length; i++) {
            long piece = addPiece("Парче од Instagram " + (i + 1), "Продадено преку DM.", "TSHIRT", dmSizes[i], dmPrices[i], "Добра состојба", "archive", "SOLD");
            order(dmBuyers[i], null, "INSTAGRAM_DM", 420 - i * 5, "CASH", "DELIVERED", 0, 0, piece, dmPrices[i], 0, false, 0);
        }

        LocalDate today = LocalDate.now();
        for (long u = 2; u <= 11; u++)
            db.update("INSERT INTO discounts(user_id,code,type,value,min_amount,valid_from,valid_to) VALUES (?,?,'LOYALTY',10,600,?,?)",
                    u, u == 2 ? "MARIJA10" : "NAZAD" + u, today.minusDays(90), today.plusMonths(6));

        web(3L, 2L, 38, "CARD", "DELIVERED", "DELIVERED", 0, sold("JACKET", 550), 550, sold("VEST", 400), 400, true);
        web(null, null, 33, "CASH", "DELIVERED", "DELIVERED", 0, sold("SWEATER", 450), 450, 0, 0, false);
        web(4L, null, 26, "CASH", "DELIVERED", "DELIVERED", 1, sold("COAT", 600), 600, sold("SKIRT", 450), 450, true);
        web(null, null, 20, "CASH", "RETURNED", "RETURNED", 2, bodysuit, 300, 0, 0, false);
        web(null, null, 17, "CARD", "DELIVERED", "DELIVERED", 0, sold("JACKET", 500), 500, 0, 0, false);
        web(null, null, 9, "CASH", "DELIVERED", "DELIVERED", 0, sold("TROUSERS", 500), 500, sold("TSHIRT", 300), 300, true);
        web(null, null, 4, "CARD", "SHIPPED", "IN_TRANSIT", 0, sold("COAT", 600), 600, 0, 0, false);
        web(null, null, 1, "CASH", "CONFIRMED", "CREATED", 0, sold("TSHIRT", 400), 400, sold("BAG", 350), 350, true);
        db.queryForObject("SELECT setval('orders_id_seq', 1041)", Long.class);
    }

    private void addBuyer(String name, String email, String hash, String size, String instagram) {
        db.update("INSERT INTO users(name,email,password_hash,role,phone,size,address,city,consent,consent_at,source,instagram_profile) "
                + "VALUES (?,?,?,'BUYER','070 000 000',?,'ул. Пример бр. 1','Скопје',true,now(),'INSTAGRAM',?)", name, email, hash, size, instagram);
    }

    private long addPiece(String title, String text, String category, String size, int price, String condition, String image, String status) {
        return db.queryForObject("INSERT INTO pieces(title,description,category,size,price,item_condition,status,image_url) VALUES (?,?,?,?,?,?,?,?) RETURNING id",
                Long.class, title, text, category, size, price, condition, status, "/pieces/" + image + ".webp");
    }

    private long sold(String category, int price) {
        String title = Map.of("JACKET", "Тексас јакна", "VEST", "Плетен елек", "SWEATER", "Волнен џемпер", "COAT", "Долго палто", "SKIRT", "Карирано здолниште",
                "TROUSERS", "Црни панталони", "TSHIRT", "Бела маица", "BAG", "Црна чанта").get(category);
        return addPiece(title, "Демо парче од претходна нарачка.", category, category.equals("BAG") ? "UNI" : "L", price, "Добра состојба", "archive", "SOLD");
    }

    private void web(Long user, Long discount, int daysAgo, String method, String status, String shipment, int attempts,
                     long first, int price, long second, int secondPrice, boolean secondFromRecommendation) {
        int items = price + secondPrice;
        long id = order(user, discount, "WEB", daysAgo, method, status, discount == null ? 0 : items / 10,
                items >= app.freeDeliveryFrom() ? 0 : app.deliveryPrice(), first, price, second, secondFromRecommendation, secondPrice);
        int cash = method.equals("CASH") ? db.queryForObject("SELECT total FROM orders WHERE id=?", Integer.class, id) : 0;
        Instant created = Instant.now().minus(Duration.ofDays(daysAgo));
        db.update("INSERT INTO shipments(order_id,courier,tracking_number,status,attempts,cash_to_collect,created_at,delivered_at) VALUES (?,'Демо курир',?,?,?,?,?,?)",
                id, "MK%09d".formatted(id), shipment, attempts, cash, ts(created), shipment.equals("DELIVERED") ? ts(created.plus(Duration.ofHours(20))) : null);
    }

    private long order(Long user, Long discount, String source, int daysAgo, String method, String status, int discountAmount, int delivery,
                       long piece, int price, long second, boolean secondRec, int secondPrice) {
        Instant created = Instant.now().minus(Duration.ofDays(daysAgo));
        int items = price + secondPrice, total = items - discountAmount + delivery;
        long id = db.queryForObject("INSERT INTO orders(user_id,discount_id,created_at,status,items_total,discount_amount,delivery_price,total,payment_method,"
                + "recipient_name,recipient_email,phone,delivery_address,source) VALUES (?,?,?,?,?,?,?,?,?,'Демо купувач','demo@example.com','070 000 000','ул. Пример бр. 1, Скопје',?) RETURNING id",
                Long.class, user, discount, ts(created), status, items, discountAmount, delivery, total, method, source);
        db.update("INSERT INTO order_items VALUES (?,?,?,false)", id, piece, price);
        if (second > 0) db.update("INSERT INTO order_items VALUES (?,?,?,?)", id, second, secondPrice, secondRec);
        String payment = method.equals("CARD") ? "APPROVED" : status.equals("DELIVERED") ? "COLLECTED" : "PENDING";
        db.update("INSERT INTO payments(order_id,amount,method,status,cpay_transaction_id,created_at) VALUES (?,?,?,?,?,?)",
                id, total, method, payment, method.equals("CARD") ? "SIM-DEMO" + id : null, ts(created));
        return id;
    }

    private static OffsetDateTime ts(Instant i) { return i.atOffset(ZoneOffset.UTC); }
}
