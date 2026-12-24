package pk.scamshield.analysis.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import pk.scamshield.analysis.Indicator;

/** FR-RB-01 to FR-RB-05. Each rule has a case that fires and a case that must not fire (rules.md 21). */
class RuleEngineTest {

    private final RuleSet rules = TestRules.load();
    private final RuleEngine engine = new RuleEngine(rules, new UrlChecker(rules));

    private Set<String> codes(String text) {
        return engine.analyze(text).stream().map(Indicator::code).collect(Collectors.toSet());
    }

    private Indicator find(String text, String code) {
        return engine.analyze(text).stream().filter(i -> i.code().equals(code)).findFirst().orElse(null);
    }

    @Test
    void otpRequestIsFound() {
        Indicator otp = find("Dear customer, share your OTP now to keep your account active.", "OTP_REQUEST");
        assertTrue(otp != null, "OTP request should be found");
        assertEquals("share your OTP", otp.matchedText());
    }

    @Test
    void pinRequestIsFound() {
        assertTrue(codes("Please send your PIN to confirm the payment.").contains("OTP_REQUEST"));
    }

    @Test
    void upperCaseIsFound() {
        assertTrue(codes("SHARE YOUR OTP IMMEDIATELY").contains("OTP_REQUEST"));
    }

    @Test
    void genuineOtpMessageIsNotFlagged() {
        assertEquals(Set.of(), codes("Your OTP is 4821. Never share it with anyone."));
    }

    @Test
    void warningWithCurlyApostropheIsNotFlagged() {
        assertFalse(codes("Don\u2019t share your OTP with anyone, even the bank.").contains("OTP_REQUEST"));
    }

    @Test
    void similarWordsAreNotMatched() {
        assertEquals(Set.of(), codes("The pinned message is about spinning wheels."));
    }

    @Test
    void urgentThreatIsFound() {
        Indicator urgent = find("Your account will be blocked today.", "URGENT_THREAT");
        assertTrue(urgent != null, "urgent wording should be found");
        assertEquals("will be blocked", urgent.matchedText());
    }

    @Test
    void prizeClaimIsFound() {
        assertTrue(codes("Congratulations! You have won Rs. 50,000 from BISP. Call to claim.").contains("PRIZE_LURE"));
    }

    @Test
    void ordinaryCongratulationsIsNotAPrize() {
        assertEquals(Set.of(), codes("Congratulations on your promotion! Dinner is on me."));
    }

    @Test
    void calmMessageIsNotUrgent() {
        assertEquals(Set.of(), codes("Hi, are we still meeting for lunch tomorrow?"));
    }

    @Test
    void bankNameAloneIsNotFlagged() {
        assertEquals(Set.of(), codes("HBL: Rs 500 was debited from your account."));
    }

    @Test
    void bankNameWithOtherSignsIsFlagged() {
        assertTrue(codes("HBL alert: share your OTP now.").contains("BANK_IMPERSONATION"));
    }

    @Test
    void fullScamMessageGivesThreeReasons() {
        String text = "Share your OTP now or your account will be blocked: http://bit.ly/x";
        assertEquals(Set.of("OTP_REQUEST", "URGENT_THREAT", "SUSPICIOUS_LINK"), codes(text));
        assertEquals("http://bit.ly/x", find(text, "SUSPICIOUS_LINK").matchedText());
    }

    @Test
    void everyMatchedTextIsCopiedFromTheMessage() {
        List<String> messages = List.of(
                "Share your OTP now or your account will be blocked: http://bit.ly/x",
                "HBL ALERT! Don't delay. Send your PIN to hbl-verify.com/login immediately.",
                "Claim your prize at www.daraz-win.example.xyz today.");
        for (String message : messages) {
            for (Indicator indicator : engine.analyze(message)) {
                assertTrue(message.contains(indicator.matchedText()), "not found in message: " + indicator.matchedText());
                assertFalse(indicator.explanation().isBlank(), "every indicator needs an explanation (FR-RB-05)");
            }
        }
    }
}
