package pk.scamshield.analysis.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import pk.scamshield.analysis.Indicator;

/** FR-RB-04, FR-RB-07. The checker only reads the link text. */
class UrlCheckerTest {

    private final UrlChecker checker = new UrlChecker(TestRules.load());

    private String codes(String link) {
        return checker.check(link).stream().map(Indicator::code).sorted().collect(Collectors.joining(","));
    }

    private String explanation(String link) {
        return checker.check(link).stream().map(Indicator::explanation).collect(Collectors.joining(" "));
    }

    @Test
    void findsLinksInTextAndTrimsPunctuation() {
        List<String> links = checker.findLinks("Visit http://bit.ly/x, or www.example.com/a. Also hbl-verify.com/login!");
        assertEquals(List.of("http://bit.ly/x", "www.example.com/a", "hbl-verify.com/login"), links);
    }

    @Test
    void shortenedLinkIsFlagged() {
        assertEquals("SUSPICIOUS_LINK", codes("https://bit.ly/abc"));
        assertTrue(explanation("https://bit.ly/abc").contains("shortened"));
    }

    @Test
    void numericAddressWithoutHttpsIsFlagged() {
        assertTrue(explanation("http://192.168.1.5/pay").contains("number instead of a website name"));
        assertTrue(explanation("http://192.168.1.5/pay").contains("HTTPS"));
    }

    @Test
    void officialSiteOverHttpsIsNotFlagged() {
        assertEquals("", codes("https://www.hbl.com/login"));
        assertEquals("", codes("https://www.daraz.pk/shop/example"));
    }

    @Test
    void officialSiteWithoutHttpsIsFlagged() {
        assertEquals("SUSPICIOUS_LINK", codes("http://www.daraz.pk/shop"));
    }

    @Test
    void lookAlikeAddressIsFlagged() {
        assertEquals("PAYMENT_OR_LOGIN_LINK,SUSPICIOUS_LINK", codes("https://hbl-verify.com/login"));
        assertTrue(explanation("https://hbl-verify.com/login").contains("hbl"));
        assertEquals("SUSPICIOUS_LINK", codes("https://easypaisa-pk.com/"));
    }

    @Test
    void shortBrandNameMustBeAWholeWord() {
        assertEquals("", codes("https://publicservice.com/news"));
    }

    @Test
    void atSignTrickIsFlagged() {
        assertTrue(explanation("https://daraz.pk@evil.example.xyz/x").contains("@ sign"));
    }

    @Test
    void lookAlikeCharactersAreFlagged() {
        assertTrue(explanation("https://xn--hbl-9ra.com").contains("special characters"));
    }

    @Test
    void ordinaryLinkIsNotFlagged() {
        assertEquals("", codes("https://www.example.com/news/today"));
    }
}
