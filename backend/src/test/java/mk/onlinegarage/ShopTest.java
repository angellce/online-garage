package mk.onlinegarage;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.*;
import java.util.concurrent.*;
import mk.onlinegarage.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class ShopTest {
    static final int BLAZER = 1, PANTS = 2, SWEATER = 3, BAG = 4, VEST = 5, SKORT = 6, COAT = 7, BODYSUIT = 8, METALLIC = 9;
    @Autowired MockMvc mvc;
    @Autowired DemoDataService demo;
    @Autowired CartService carts;
    @Autowired JdbcTemplate db;

    @BeforeEach void reset() { demo.reset(); }

    class Browser {
        final Map<String, Cookie> cookies = new HashMap<>();
        ResultActions send(MockHttpServletRequestBuilder r, String json) throws Exception {
            if (!cookies.isEmpty()) r.cookie(cookies.values().toArray(Cookie[]::new));
            if (json != null) r.contentType(MediaType.APPLICATION_JSON).content(json);
            var result = mvc.perform(r);
            for (var c : result.andReturn().getResponse().getCookies()) if (c.getMaxAge() == 0) cookies.remove(c.getName()); else cookies.put(c.getName(), c);
            return result;
        }
        ResultActions add(int piece) throws Exception { return send(post("/api/cart/items"), "{\"pieceId\":" + piece + "}"); }
        ResultActions cart() throws Exception { return send(get("/api/cart"), null); }
        ResultActions code(String code) throws Exception { return send(post("/api/cart/discount"), "{\"code\":\"" + code + "\"}"); }
        ResultActions order(String extra) throws Exception {
            return send(post("/api/orders"), "{\"name\":\"Тест Купувач\",\"phone\":\"070 111 222\",\"email\":\"Test@Example.com\",\"address\":\"ул. Тест 1\",\"city\":\"Скопје\"," + extra + "}");
        }
        Browser login(String email, String password) throws Exception {
            send(post("/api/auth/login"), "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}").andExpect(status().isOk());
            return this;
        }
        ResultActions move(int order, String to) throws Exception { return send(put("/api/admin/orders/" + order + "/shipment"), "{\"status\":\"" + to + "\"}"); }
    }
    Browser guest() { return new Browser(); }
    Browser marija() throws Exception { return guest().login("marija@example.com", "marija-test"); }
    Browser manager() throws Exception { return guest().login("admin@onlinegarage.example", "admin-test"); }
    String pieceStatus(int piece) { return db.queryForObject("SELECT status FROM pieces WHERE id=?", String.class, piece); }
    static final String CARD = "\"method\":\"CARD\",\"cardToken\":\"DEMO_APPROVE\"", CASH = "\"method\":\"CASH\"";
    List<Integer> recommended(ResultActions r) throws Exception { return JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.recommendations[*].id"); }

    @Test void onlyOneOfTenBuyersGetsThePiece() throws Exception {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(10)) {
            var results = new ArrayList<Future<Boolean>>();
            for (int i = 0; i < 10; i++) {
                var buyer = new Buyer(null, UUID.randomUUID().toString());
                results.add(pool.submit(() -> { start.await(); try { carts.add(buyer, BLAZER, false); return true; } catch (ShopException e) { return false; } }));
            }
            start.countDown();
            int won = 0;
            for (var r : results) if (r.get()) won++;
            assertThat(won).isEqualTo(1);
        }
        assertThat(db.queryForObject("SELECT count(*) FROM cart_items", Integer.class)).isEqualTo(1);
    }

    @Test void oneCartOrderedTwiceAtTheSameMomentGivesOneOrder() throws Exception {
        var g = guest(); g.add(BLAZER);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> g.order(CASH).andReturn().getResponse().getStatus());
            var b = pool.submit(() -> g.order(CASH).andReturn().getResponse().getStatus());
            assertThat(List.of(a.get(), b.get())).containsExactlyInAnyOrder(201, 409);
        }
    }

    @Test void reservedPieceIsShownAsReservedAndFreedWhenRemoved() throws Exception {
        var g = guest();
        g.add(BLAZER).andExpect(status().isOk()).andExpect(jsonPath("$.secondsLeft").value(org.hamcrest.Matchers.greaterThan(890)));
        guest().send(get("/api/pieces/" + BLAZER), null).andExpect(jsonPath("$.status").value("RESERVED"));
        guest().add(BLAZER).andExpect(status().isConflict());
        g.send(delete("/api/cart/items/" + BLAZER), null).andExpect(jsonPath("$.items").isEmpty());
        assertThat(pieceStatus(BLAZER)).isEqualTo("AVAILABLE");
    }

    @Test void reservationExpiresAfterFifteenMinutes() throws Exception {
        var g = guest(); g.add(BLAZER);
        db.update("UPDATE carts SET expires_at = now() - interval '1 second'");
        g.order(CASH).andExpect(status().isConflict());
        g.cart().andExpect(jsonPath("$.items").isEmpty());
        assertThat(pieceStatus(BLAZER)).isEqualTo("AVAILABLE");
        guest().add(BLAZER).andExpect(status().isOk());
    }

    @Test void guestGetsRecommendationsInTheSizeOfThePiece() throws Exception {
        assertThat(recommended(guest().add(BLAZER))).containsExactly(PANTS, SWEATER, BAG);
        assertThat(recommended(guest().add(BODYSUIT))).containsExactly(PANTS, BAG, COAT);
    }

    @Test void loggedInBuyerGetsHerOwnSize() throws Exception {
        assertThat(recommended(marija().add(COAT))).containsExactly(BLAZER, PANTS, SWEATER);
    }

    @Test void noRecommendationForAnEmptyCart() throws Exception { assertThat(recommended(guest().cart())).isEmpty(); }

    @Test void exampleFromTheMockups() throws Exception {
        var m = marija();
        m.add(BLAZER).andExpect(jsonPath("$.total").value(550)).andExpect(jsonPath("$.missingForFreeDelivery").value(600));
        m.add(SWEATER);
        m.add(PANTS).andExpect(jsonPath("$.deliveryPrice").value(0)).andExpect(jsonPath("$.total").value(1050));
        m.order(CARD).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(1042)).andExpect(jsonPath("$.status").value("PAID"))
            .andExpect(jsonPath("$.shipment.status").value("CREATED")).andExpect(jsonPath("$.shipment.cashToCollect").value(0))
            .andExpect(jsonPath("$.items[?(@.fromRecommendation == true)]").value(org.hamcrest.Matchers.hasSize(2)));
        assertThat(List.of(pieceStatus(BLAZER), pieceStatus(SWEATER), pieceStatus(PANTS))).containsOnly("SOLD");
        m.cart().andExpect(jsonPath("$.items").isEmpty());
    }

    @Test void deliveryIsFreeFromExactlyOneThousand() {
        assertThat(carts.deliveryPrice(999)).isEqualTo(150);
        assertThat(carts.deliveryPrice(1000)).isZero();
    }

    @Test void loyaltyCodeRules() throws Exception {
        var g = guest(); g.add(COAT);
        g.code("MARIJA10").andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Најави се за да го искористиш својот личен код."));
        g.code("NEMA").andExpect(jsonPath("$.message").value("Овој код не постои."));
        var m = marija();
        m.add(METALLIC);
        m.code("MARIJA10").andExpect(jsonPath("$.message").value("Кодот важи за нарачка од најмалку 600 ден."));
        m.code("NAZAD3").andExpect(jsonPath("$.message").value("Овој код е личен и припаѓа на друг купувач."));
        m.add(SWEATER);
        m.code("marija10").andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(85));
        db.update("UPDATE discounts SET valid_to = current_date - 1 WHERE code='MARIJA10'");
        m.code("MARIJA10").andExpect(jsonPath("$.message").value("Кодот не е активен или е истечен."));
        db.update("UPDATE discounts SET valid_to = current_date WHERE code='MARIJA10'");
        m.order(CASH + ",\"code\":\"MARIJA10\"").andExpect(status().isCreated()).andExpect(jsonPath("$.discountAmount").value(85)).andExpect(jsonPath("$.total").value(850 - 85 + 150));
        m.add(BLAZER); m.add(VEST);
        m.code("MARIJA10").andExpect(jsonPath("$.message").value("Кодот е веќе искористен."));
        m.order(CASH + ",\"code\":\"MARIJA10\"").andExpect(status().isBadRequest());
    }

    @Test void declinedCardKeepsTheCartSoTheBuyerCanPayInCash() throws Exception {
        var g = guest(); g.add(BLAZER);
        g.order("\"method\":\"CARD\",\"cardToken\":\"DEMO_DECLINE\"").andExpect(status().isPaymentRequired());
        assertThat(pieceStatus(BLAZER)).isEqualTo("RESERVED");
        g.order(CASH).andExpect(status().isCreated()).andExpect(jsonPath("$.paymentStatus").value("PENDING")).andExpect(jsonPath("$.shipment.cashToCollect").value(550));
    }

    @Test void cardOrderCanBeDelivered() throws Exception {
        var g = guest(); g.add(BLAZER); g.order(CARD);
        var a = manager();
        for (var s : List.of("PICKED_UP", "IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED")) a.move(1042, s).andExpect(status().isOk());
        a.move(1042, "RETURNING").andExpect(status().isConflict());
        g.send(post("/api/track"), "{\"orderId\":1042,\"email\":\"test@example.com\"}").andExpect(jsonPath("$.status").value("DELIVERED")).andExpect(jsonPath("$.paymentStatus").value("APPROVED"));
    }

    @Test void cashIsCollectedOnDelivery() throws Exception {
        var g = guest(); g.add(BLAZER); g.order(CASH);
        var a = manager();
        for (var s : List.of("PICKED_UP", "IN_TRANSIT", "OUT_FOR_DELIVERY")) a.move(1042, s);
        a.move(1042, "DELIVERED").andExpect(jsonPath("$.paymentStatus").value("COLLECTED"));
    }

    @Test void twoFailedAttemptsReturnThePieceToTheCatalog() throws Exception {
        var g = guest(); g.add(BLAZER); g.order(CASH);
        var a = manager();
        for (var s : List.of("PICKED_UP", "IN_TRANSIT", "OUT_FOR_DELIVERY", "FAILED_ATTEMPT")) a.move(1042, s).andExpect(status().isOk());
        a.move(1042, "RETURNING").andExpect(status().isConflict());
        for (var s : List.of("OUT_FOR_DELIVERY", "FAILED_ATTEMPT")) a.move(1042, s).andExpect(status().isOk());
        a.move(1042, "OUT_FOR_DELIVERY").andExpect(status().isConflict());
        for (var s : List.of("RETURNING", "RETURNED")) a.move(1042, s).andExpect(status().isOk());
        assertThat(pieceStatus(BLAZER)).isEqualTo("AVAILABLE");
        var next = guest(); next.add(BLAZER); next.order(CASH).andExpect(status().isCreated());
    }

    @Test void cancelOnlyBeforePickup() throws Exception {
        var g = guest(); g.add(BLAZER); g.order(CASH); g.add(BAG); g.order(CASH);
        g.send(post("/api/orders/1042/cancel"), "{\"email\":\"other@example.com\"}").andExpect(status().isNotFound());
        g.send(post("/api/orders/1042/cancel"), "{\"email\":\"test@example.com\"}").andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(pieceStatus(BLAZER)).isEqualTo("AVAILABLE");
        manager().move(1043, "PICKED_UP");
        g.send(post("/api/orders/1043/cancel"), "{\"email\":\"test@example.com\"}").andExpect(status().isConflict());
    }

    @Test void privateDataIsProtected() throws Exception {
        guest().send(get("/api/admin/orders"), null).andExpect(status().isUnauthorized());
        marija().send(get("/api/admin/orders"), null).andExpect(status().isForbidden());
        marija().send(post("/api/admin/reset"), "{}").andExpect(status().isForbidden());
        guest().send(get("/api/profile"), null).andExpect(status().isUnauthorized());
        guest().send(post("/api/track"), "{\"orderId\":13,\"email\":\"wrong@example.com\"}").andExpect(status().isNotFound());
        var forged = guest(); forged.cookies.put("og_auth", new Cookie("og_auth", "a.b.c"));
        forged.send(get("/api/admin/orders"), null).andExpect(status().isUnauthorized());
        forged.send(get("/api/pieces"), null).andExpect(status().isOk());
    }

    @Test void guestCartMovesToTheAccountAfterLogin() throws Exception {
        var first = marija(); first.add(BAG);
        var g = guest(); g.add(BLAZER);
        g.login("marija@example.com", "marija-test").cart().andExpect(jsonPath("$.items.length()").value(2));
        assertThat(db.queryForObject("SELECT count(*) FROM cart_items", Integer.class)).isEqualTo(2);
    }

    @Test void registration() throws Exception {
        String body = "{\"name\":\"Нова\",\"email\":\"%s\",\"password\":\"%s\",\"size\":\"S\",\"consent\":%s}";
        guest().send(post("/api/auth/register"), body.formatted("marija@example.com", "dolga-lozinka", "true")).andExpect(status().isConflict());
        guest().send(post("/api/auth/register"), body.formatted("nova@example.com", "kratka", "true")).andExpect(status().isBadRequest());
        guest().send(post("/api/auth/register"), body.formatted("nova@example.com", "dolga-lozinka", "false")).andExpect(status().isBadRequest());
        var n = guest();
        n.send(post("/api/auth/register"), body.formatted("nova@example.com", "dolga-lozinka", "true")).andExpect(status().isCreated());
        assertThat(recommended(n.add(PANTS))).containsExactly(BAG, COAT, BODYSUIT);
    }

    @Test void managerPublishesOnlyCompletePiecesAndReservedPriceIsFixed() throws Exception {
        var a = manager();
        String p = "{\"title\":\"Нова маица\",\"category\":\"TSHIRT\",\"size\":\"%s\",\"price\":300,\"condition\":\"Како нова\",\"imageUrl\":\"%s\"}";
        a.send(post("/api/admin/pieces"), p.formatted("", "/pieces/bag.webp")).andExpect(status().isBadRequest());
        a.send(post("/api/admin/pieces"), p.formatted("M", "")).andExpect(jsonPath("$.message").value("Без слика парчето не може да се објави."));
        a.send(post("/api/admin/pieces"), p.formatted("M", "/pieces/bag.webp")).andExpect(status().isCreated());
        guest().add(BLAZER);
        a.send(put("/api/admin/pieces/" + BLAZER + "/price"), "{\"price\":450}").andExpect(status().isConflict());
        a.send(put("/api/admin/pieces/" + BAG + "/price"), "{\"price\":200}").andExpect(jsonPath("$.price").value(200));
    }

    @Test void reportsMatchTheDemoOrders() throws Exception {
        var today = java.time.LocalDate.now();
        manager().send(get("/api/admin/reports?from=" + today.minusDays(60) + "&to=" + today), null).andExpect(status().isOk())
            .andExpect(jsonPath("$.returning.dm_buyers").value(10)).andExpect(jsonPath("$.returning.returned_buyers").value(2)).andExpect(jsonPath("$.returning.codes_used").value(1))
            .andExpect(jsonPath("$.average.instagram").value(400))
            .andExpect(jsonPath("$.average.orders").value(7)).andExpect(jsonPath("$.average.web").value(Math.round((950 + 450 + 1050 + 500 + 800 + 600 + 750) / 7.0)))
            .andExpect(jsonPath("$.recommendation.with_recommendation").value(4)).andExpect(jsonPath("$.recommendation.revenue").value(400 + 450 + 300 + 350))
            .andExpect(jsonPath("$.delivery.shipments").value(8)).andExpect(jsonPath("$.delivery.failed_first").value(2)).andExpect(jsonPath("$.delivery.returned").value(1))
            .andExpect(jsonPath("$.delivery.cash_to_collect").value(900));
    }
}
