package pk.scamshield.analysis.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import pk.scamshield.analysis.Indicator;

/**
 * Looks at the text of a link. It never opens, fetches or resolves it (FR-RB-07, SR-01),
 * and makes no DNS or WHOIS lookups. The QR check reuses it (FR-QR-03).
 */
public class UrlChecker {

    public static final String SUSPICIOUS_LINK = "SUSPICIOUS_LINK";
    public static final String PAYMENT_OR_LOGIN_LINK = "PAYMENT_OR_LOGIN_LINK";

    private static final Pattern LINK = Pattern.compile(
            "(?i)\\b(?:https?://|www\\.)[^\\s<>\"']+"
            + "|\\b(?:[a-z0-9-]+\\.)+(?:com|net|org|info|pk|ly|gl|link|xyz|top|click|live|site|online|app|co|me|cc|tk|ml|ga|cf|gq|icu|vip|buzz|work|support|loan|rest|shop|store|club|page|ws|io)\\b(?:/[^\\s<>\"']*)?");
    private static final Pattern IP_ADDRESS = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");

    private final RuleSet rules;

    public UrlChecker(RuleSet rules) {
        this.rules = rules;
    }

    /** Finds links in free text. The returned strings are copied exactly from the text. */
    public List<String> findLinks(String text) {
        List<String> found = new ArrayList<>();
        Matcher matcher = LINK.matcher(text);
        while (matcher.find()) {
            String link = matcher.group().replaceAll("[.,;:!?)\\]]+$", "");
            if (!link.isEmpty() && !found.contains(link)) found.add(link);
        }
        return found;
    }

    /** Checks one link and returns zero, one or two indicators. */
    public List<Indicator> check(String link) {
        Parts parts = parse(link);
        List<String> problems = new ArrayList<>();

        if (rules.shorteners().stream().anyMatch(s -> parts.host.equals(s) || parts.host.endsWith("." + s))) {
            problems.add("It is a shortened link, which hides where it really goes.");
        }
        if (IP_ADDRESS.matcher(parts.host).matches()) {
            problems.add("It uses a number instead of a website name.");
        }
        if (parts.scheme.equals("http")) {
            problems.add("It does not use HTTPS, so details you type could be seen by others.");
        }
        if (parts.hasUserInfo) {
            problems.add("It contains an @ sign, which can disguise the real website.");
        }
        if (parts.host.contains("xn--")) {
            problems.add("Its address uses special characters that can imitate a real name.");
        }
        String brand = lookAlikeOf(parts.host);
        if (brand != null) {
            problems.add("The address uses the name \"" + brand + "\" but is not that organization's official website.");
        }
        if (rules.riskyEndings().stream().anyMatch(parts.host::endsWith)) {
            problems.add("Its ending is often used for throw-away websites.");
        }

        List<Indicator> indicators = new ArrayList<>();
        if (!problems.isEmpty()) {
            indicators.add(new Indicator(SUSPICIOUS_LINK, "Suspicious link characteristics",
                    String.join(" ", problems), rules.weight(SUSPICIOUS_LINK), link));
        }
        if (!isOfficial(parts.host)) {
            String lure = lureWordIn(parts.host + parts.rest);
            if (lure != null) {
                indicators.add(new Indicator(PAYMENT_OR_LOGIN_LINK, "Link leads to a login, reward or payment page",
                        "Words like \"" + lure + "\" in a link are often used to lure people into giving details.",
                        rules.weight(PAYMENT_OR_LOGIN_LINK), link));
            }
        }
        return indicators;
    }

    private String lookAlikeOf(String host) {
        for (Map.Entry<String, List<String>> brand : rules.brands().entrySet()) {
            boolean official = brand.getValue().stream().anyMatch(d -> host.equals(d) || host.endsWith("." + d));
            if (!official && usesBrandName(host, brand.getKey())) return brand.getKey();
        }
        return null;
    }

    /** Long names match anywhere in the host. Short names must be a whole word, so "public" does not match "ubl". */
    private static boolean usesBrandName(String host, String brand) {
        if (brand.length() >= 5) return host.contains(brand);
        for (String word : host.split("[.\\-]")) {
            if (word.equals(brand)) return true;
        }
        return false;
    }

    private boolean isOfficial(String host) {
        return rules.brands().values().stream().flatMap(List::stream)
                .anyMatch(d -> host.equals(d) || host.endsWith("." + d));
    }

    private String lureWordIn(String text) {
        return rules.lureWords().stream().filter(text::contains).findFirst().orElse(null);
    }

    private record Parts(String scheme, String host, String rest, boolean hasUserInfo) {
    }

    private static Parts parse(String link) {
        String rest = link.trim();
        String scheme = "";
        int schemeEnd = rest.indexOf("://");
        if (schemeEnd > 0) {
            scheme = rest.substring(0, schemeEnd).toLowerCase(Locale.ROOT);
            rest = rest.substring(schemeEnd + 3);
        }
        int pathStart = 0;
        while (pathStart < rest.length() && "/?#".indexOf(rest.charAt(pathStart)) < 0) pathStart++;
        String authority = rest.substring(0, pathStart);
        String path = rest.substring(pathStart).toLowerCase(Locale.ROOT);

        boolean hasUserInfo = authority.contains("@");
        if (hasUserInfo) authority = authority.substring(authority.lastIndexOf('@') + 1);
        int colon = authority.indexOf(':');
        if (colon >= 0) authority = authority.substring(0, colon);
        String host = authority.toLowerCase(Locale.ROOT);
        if (host.startsWith("www.")) host = host.substring(4);
        return new Parts(scheme, host, path, hasUserInfo);
    }
}
