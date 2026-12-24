package pk.scamshield.analysis.rules;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The contents of rules.yml. Plain Java, so it can be tested without Spring. */
public record RuleSet(
        Map<String, Integer> weights, int highThreshold, int mediumThreshold,
        List<String> otpTerms, List<String> requestVerbs, List<String> safePhrases,
        List<String> urgentPhrases, List<String> prizePhrases, List<String> bankNames,
        List<String> shorteners, List<String> riskyEndings, List<String> lureWords,
        Map<String, List<String>> brands) {

    public int weight(String code) {
        Integer value = weights.get(code);
        if (value == null) throw new IllegalStateException("rules.yml has no weight for " + code);
        return value;
    }

    /** Builds the rules from the map that the YAML reader produces. A missing key stops the app at start-up. */
    public static RuleSet from(Map<String, Object> root) {
        Map<String, Object> weightMap = section(root, "weights");
        Map<String, Integer> weights = new LinkedHashMap<>();
        weightMap.forEach((code, value) -> weights.put(code, ((Number) value).intValue()));

        Map<String, Object> thresholds = section(root, "thresholds");
        Map<String, Object> otp = section(root, "otp");
        Map<String, Object> links = section(root, "links");

        Map<String, List<String>> brands = new LinkedHashMap<>();
        section(links, "brands").forEach((brand, domains) -> brands.put(brand, strings(domains, "links.brands." + brand)));

        return new RuleSet(
                weights,
                ((Number) require(thresholds, "high")).intValue(),
                ((Number) require(thresholds, "medium")).intValue(),
                strings(require(otp, "terms"), "otp.terms"),
                strings(require(otp, "request_verbs"), "otp.request_verbs"),
                strings(require(otp, "safe_phrases"), "otp.safe_phrases"),
                strings(require(section(root, "urgent"), "phrases"), "urgent.phrases"),
                strings(require(section(root, "prize"), "phrases"), "prize.phrases"),
                strings(require(section(root, "banks"), "names"), "banks.names"),
                strings(require(links, "shorteners"), "links.shorteners"),
                strings(require(links, "risky_endings"), "links.risky_endings"),
                strings(require(links, "lure_words"), "links.lure_words"),
                brands);
    }

    private static Object require(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) throw new IllegalStateException("rules.yml is missing \"" + key + "\"");
        return value;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> section(Map<String, Object> map, String key) {
        return (Map<String, Object>) require(map, key);
    }

    private static List<String> strings(Object value, String name) {
        if (!(value instanceof List<?> list) || list.isEmpty()) {
            throw new IllegalStateException("rules.yml \"" + name + "\" must be a non-empty list");
        }
        return list.stream().map(String::valueOf).toList();
    }
}
