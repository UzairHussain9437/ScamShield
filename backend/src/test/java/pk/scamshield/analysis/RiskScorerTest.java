package pk.scamshield.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import pk.scamshield.analysis.rules.RuleEngine;
import pk.scamshield.analysis.rules.RuleSet;
import pk.scamshield.analysis.rules.UrlChecker;

/** FR-RK-01 to FR-RK-04 and SR-02, SR-05. */
class RiskScorerTest {

    private final RuleSet rules = pk.scamshield.analysis.rules.TestRulesAccess.load();
    private final RiskScorer scorer = new RiskScorer(rules);
    private final RuleEngine engine = new RuleEngine(rules, new UrlChecker(rules));

    private RiskScorer.Scored scoreOf(String text) {
        return scorer.score(engine.analyze(text));
    }

    private Indicator indicator(String code, int weight) {
        return new Indicator(code, code, "reason", weight, "x");
    }

    @Test
    void otpAloneIsMedium() {
        assertEquals(RiskLevel.MEDIUM, scoreOf("Please share your OTP.").level());
    }

    @Test
    void otpWithThreatIsHigh() {
        RiskLevel level = scoreOf("Share your OTP or your account will be blocked.").level();
        assertEquals(RiskLevel.HIGH, level);
    }

    @Test
    void urgentWordsAloneStayLow() {
        assertEquals(RiskLevel.LOW, scoreOf("Please call me immediately about dinner.").level());
    }

    @Test
    void shortenedLinkAloneIsMedium() {
        assertEquals(RiskLevel.MEDIUM, scoreOf("Your parcel details: http://bit.ly/abc").level());
    }

    @Test
    void prizeClaimAloneIsMediumWithPrizeCategory() {
        RiskScorer.Scored scored = scoreOf("You have won Rs. 50,000 in the lucky draw. Call 0300 to collect.");
        assertEquals(RiskLevel.MEDIUM, scored.level());
        assertEquals("Prize or lottery scam", scored.category());
    }

    @Test
    void genuineOtpMessageIsLow() {
        RiskScorer.Scored scored = scoreOf("Your OTP is 4821. Never share it with anyone.");
        assertEquals(RiskLevel.LOW, scored.level());
        assertEquals(0, scored.score());
        assertEquals("NO_STRONG_SIGNS", scored.level().verdict());
    }

    @Test
    void fullScamMessageIsHighWithOtpCategory() {
        RiskScorer.Scored scored = scoreOf("Share your OTP now or your account will be blocked: http://bit.ly/x");
        assertEquals(RiskLevel.HIGH, scored.level());
        assertEquals(90, scored.score());
        assertEquals("OTP phishing", scored.category());
    }

    @Test
    void sameKindOfWarningCountsOnce() {
        RiskScorer.Scored scored = scorer.score(List.of(indicator("SUSPICIOUS_LINK", 30), indicator("SUSPICIOUS_LINK", 30)));
        assertEquals(30, scored.score());
    }

    @Test
    void scoreIsCappedAt100() {
        RiskScorer.Scored scored = scorer.score(List.of(indicator("A", 70), indicator("B", 70)));
        assertEquals(100, scored.score());
    }

    @Test
    void lowRiskHasNoCategoryAndNeverSaysSafe() {
        RiskScorer.Scored scored = scoreOf("See you at the meeting.");
        assertEquals(null, scored.category());
        assertFalse(scored.advice().toLowerCase().contains("safe"), "SR-02: never say safe");
    }

    @Test
    void mediumAndHighAdviceIsCareful() {
        assertTrue(scoreOf("Share your OTP now or your account will be blocked.").advice().contains("official number"));
        assertTrue(scoreOf("Please share your OTP.").advice().contains("official number"));
    }
}
