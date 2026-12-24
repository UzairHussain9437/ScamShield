package pk.scamshield.analysis;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import pk.scamshield.analysis.rules.RuleSet;

/** Turns indicators into a score and a level (design answer to OD-3 for FYP-I). */
public class RiskScorer {

    public record Scored(int score, RiskLevel level, String category, String advice) {
    }

    private final RuleSet rules;

    public RiskScorer(RuleSet rules) {
        this.rules = rules;
    }

    public Scored score(List<Indicator> indicators) {
        // Each kind of warning sign counts once, even if it appears several times.
        Set<String> seen = new HashSet<>();
        int total = 0;
        for (Indicator indicator : indicators) {
            if (seen.add(indicator.code())) total += indicator.weight();
        }
        int score = Math.min(100, total);
        RiskLevel level = score >= rules.highThreshold() ? RiskLevel.HIGH
                : score >= rules.mediumThreshold() ? RiskLevel.MEDIUM : RiskLevel.LOW;
        return new Scored(score, level, level == RiskLevel.LOW ? null : category(seen), advice(level));
    }

    private static String category(Set<String> codes) {
        if (codes.contains("OTP_REQUEST")) return "OTP phishing";
        if (codes.contains("PRIZE_LURE")) return "Prize or lottery scam";
        if (codes.contains("BANK_IMPERSONATION")) return "Bank impersonation";
        if (codes.contains("SUSPICIOUS_LINK") || codes.contains("PAYMENT_OR_LOGIN_LINK")) return "Suspicious link";
        return "Pressure tactics";
    }

    /** SR-05: careful advice, never "safe". */
    private static String advice(RiskLevel level) {
        return switch (level) {
            case HIGH -> "Do not reply, do not click any link and do not share your OTP or PIN. "
                    + "If you are unsure, contact the organization on its official number.";
            case MEDIUM -> "Be careful. Do not reply or click any link until you have checked with the organization on its official number.";
            case LOW -> "We did not find strong warning signs, but stay careful. Never share your OTP or PIN with anyone.";
        };
    }
}
