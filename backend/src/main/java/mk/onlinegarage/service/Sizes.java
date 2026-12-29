package mk.onlinegarage.service;

import java.util.*;

public final class Sizes {
    public static final String ONE_SIZE = "UNI";
    private static final Map<String, List<String>> LABELS = Map.of(
            "XS", List.of("XS", "XS-S", "34"), "S", List.of("S", "XS-S", "S-M", "36"), "M", List.of("M", "S-M", "M-L", "38"),
            "L", List.of("L", "M-L", "L-XL", "40"), "XL", List.of("XL", "L-XL", "42"));
    public static final List<String> BUYER = List.of("XS", "S", "M", "L", "XL");
    public static final Set<String> ALL_LABELS;
    static {
        var all = new TreeSet<String>(List.of(ONE_SIZE));
        LABELS.values().forEach(all::addAll);
        ALL_LABELS = Collections.unmodifiableSet(all);
    }

    static Set<String> buyerSizes(String label) {
        var out = new HashSet<String>();
        LABELS.forEach((size, labels) -> { if (labels.contains(label)) out.add(size); });
        return out;
    }

    static Set<String> labelsFor(Collection<String> buyerSizes) {
        var out = new HashSet<>(Set.of(ONE_SIZE));
        buyerSizes.forEach(s -> out.addAll(LABELS.getOrDefault(s, List.of())));
        return out;
    }

    private Sizes() {}
}
