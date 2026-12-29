package mk.onlinegarage.service;

import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class ReportService {
    private final NamedParameterJdbcTemplate db;

    private static final String WEB = " o.source = 'WEB' AND (o.created_at AT TIME ZONE 'Europe/Skopje')::date BETWEEN :from AND :to ";
    private static final String SOLD = WEB + " AND o.status NOT IN ('CANCELLED','RETURNED') ";

    @Transactional(readOnly = true)
    public Map<String, Object> all(LocalDate from, LocalDate to) {
        var p = Map.of("from", from, "to", to);
        var out = new LinkedHashMap<String, Object>();
        out.put("returning", db.queryForMap("""
            WITH dm AS (SELECT DISTINCT user_id FROM orders WHERE source = 'INSTAGRAM_DM' AND user_id IS NOT NULL)
            SELECT (SELECT count(*) FROM dm) AS dm_buyers,
                   (SELECT count(DISTINCT o.user_id) FROM orders o JOIN dm USING (user_id) WHERE o.status <> 'CANCELLED' AND""" + WEB + """
                   ) AS returned_buyers,
                   (SELECT count(*) FROM orders o JOIN discounts d ON d.id = o.discount_id
                     WHERE d.type = 'LOYALTY' AND o.status <> 'CANCELLED' AND""" + WEB + ") AS codes_used", p));
        out.put("average", db.queryForMap("SELECT coalesce(round(avg(o.items_total)),0)::int AS web, count(*) AS orders, "
            + "(SELECT coalesce(round(avg(items_total)),0)::int FROM orders WHERE source = 'INSTAGRAM_DM') AS instagram FROM orders o WHERE" + SOLD, p));
        out.put("averageByWeek", db.queryForList("SELECT date_trunc('week', o.created_at AT TIME ZONE 'Europe/Skopje')::date::text AS week, "
            + "round(avg(o.items_total))::int AS average, count(*) AS orders FROM orders o WHERE" + SOLD + "GROUP BY 1 ORDER BY 1", p));
        out.put("recommendation", db.queryForMap("""
            WITH x AS (SELECT o.id, o.items_total, bool_or(i.from_recommendation) AS rec,
                              sum(i.price) FILTER (WHERE i.from_recommendation) AS revenue
                       FROM orders o JOIN order_items i ON i.order_id = o.id WHERE""" + SOLD + """
                       GROUP BY o.id)
            SELECT count(*) AS orders, count(*) FILTER (WHERE rec) AS with_recommendation, coalesce(sum(revenue),0)::int AS revenue,
                   coalesce(round(avg(items_total) FILTER (WHERE rec)),0)::int AS average_with,
                   coalesce(round(avg(items_total) FILTER (WHERE NOT rec)),0)::int AS average_without FROM x""", p));
        out.put("delivery", db.queryForMap("""
            SELECT count(*) AS shipments, count(*) FILTER (WHERE s.attempts > 0) AS failed_first,
                   count(*) FILTER (WHERE s.status IN ('RETURNING','RETURNED')) AS returned,
                   coalesce(sum(s.cash_to_collect) FILTER (WHERE s.status NOT IN ('DELIVERED','RETURNING','RETURNED','CANCELLED')),0)::int AS cash_to_collect
            FROM shipments s JOIN orders o ON o.id = s.order_id WHERE""" + WEB, p));
        out.put("deliveryByStatus", db.queryForList("SELECT s.status, count(*) AS count FROM shipments s JOIN orders o ON o.id = s.order_id WHERE"
            + WEB + "GROUP BY 1 ORDER BY 2 DESC", p));
        return out;
    }
}
