package pk.scamshield.analysis.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import pk.scamshield.analysis.Indicator;

/**
 * Finds warning signs in message text (FR-RB-01 to FR-RB-05). It only reads the text.
 * Each rule gives at most one indicator, and links are handled by UrlChecker.
 */
public class RuleEngine {

    public static final String OTP_REQUEST = "OTP_REQUEST";
    public static final String URGENT_THREAT = "URGENT_THREAT";
    public static final String BANK_IMPERSONATION = "BANK_IMPERSONATION";
    public static final String PRIZE_LURE = "PRIZE_LURE";

    private static final Pattern SENTENCE_BREAK = Pattern.compile("(?<=[.!?])\\s+|\\R+");

    private final RuleSet rules;
    private final UrlChecker urlChecker;
    private final Pattern otpTerms;
    private final Pattern requestVerbs;
    private final List<Pattern> safePhrases;
    private final List<Pattern> urgentPhrases;
    private final List<Pattern> prizePhrases;
    private final Pattern bankNames;

    public RuleEngine(RuleSet rules, UrlChecker urlChecker) {
        this.rules = rules;
        this.urlChecker = urlChecker;
        this.otpTerms = words(rules.otpTerms());
        this.requestVerbs = words(rules.requestVerbs());
        this.safePhrases = rules.safePhrases().stream().map(RuleEngine::phrase).toList();
        this.urgentPhrases = rules.urgentPhrases().stream().map(RuleEngine::phrase).toList();
        this.prizePhrases = rules.prizePhrases().stream().map(RuleEngine::phrase).toList();
        this.bankNames = words(rules.bankNames());
    }

    public List<Indicator> analyze(String text) {
        String original = text;
        String norm = text.replace('\u2019', '\''); // curly apostrophe; same length, so positions still match

        List<Indicator> indicators = new ArrayList<>();
        List<Indicator> links = new ArrayList<>();
        for (String link : urlChecker.findLinks(original)) links.addAll(urlChecker.check(link));

        Indicator otp = otpRequest(original, norm);
        Indicator urgent = urgentThreat(original, norm);
        if (otp != null) indicators.add(otp);
        if (urgent != null) indicators.add(urgent);
        Indicator prize = prizeLure(original, norm);
        if (prize != null) indicators.add(prize);
        indicators.addAll(links);

        // A bank name alone is normal. It only counts together with another warning sign or a link.
        boolean otherSigns = otp != null || urgent != null || prize != null || !urlChecker.findLinks(original).isEmpty();
        Indicator bank = otherSigns ? bankImpersonation(original, norm) : null;
        if (bank != null) indicators.add(bank);
        return indicators;
    }

    /** "Share your OTP" fires. "Your OTP is 4821. Never share it." does not. */
    private Indicator otpRequest(String original, String norm) {
        Matcher breaks = SENTENCE_BREAK.matcher(norm);
        int start = 0;
        while (true) {
            boolean more = breaks.find();
            int end = more ? breaks.start() : norm.length();
            if (end > start) {
                Indicator found = otpInSentence(original, norm, start, end);
                if (found != null) return found;
            }
            if (!more) return null;
            start = breaks.end();
        }
    }

    private Indicator otpInSentence(String original, String norm, int start, int end) {
        String sentence = norm.substring(start, end);
        if (safePhrases.stream().anyMatch(p -> p.matcher(sentence).find())) return null;
        Matcher term = otpTerms.matcher(sentence);
        Matcher verb = requestVerbs.matcher(sentence);
        if (!term.find() || !verb.find()) return null;

        int from = Math.min(term.start(), verb.start());
        int to = Math.max(term.end(), verb.end());
        if (to - from > 80) { from = term.start(); to = term.end(); } // keep the highlight short
        return new Indicator(OTP_REQUEST, "OTP requested",
                "Banks and shops never ask you to share an OTP, PIN or password in a message.",
                rules.weight(OTP_REQUEST), original.substring(start + from, start + to));
    }

    private Indicator urgentThreat(String original, String norm) {
        for (Pattern phrase : urgentPhrases) {
            Matcher match = phrase.matcher(norm);
            if (match.find()) {
                return new Indicator(URGENT_THREAT, "Urgent language / account threat",
                        "Scammers rush you with threats so that you do not stop to check.",
                        rules.weight(URGENT_THREAT), original.substring(match.start(), match.end()));
            }
        }
        return null;
    }

    private Indicator prizeLure(String original, String norm) {
        for (Pattern phrase : prizePhrases) {
            Matcher match = phrase.matcher(norm);
            if (match.find()) {
                return new Indicator(PRIZE_LURE, "Prize or reward claim",
                        "Messages that say you have won something are a common way to trick people into paying or sharing details.",
                        rules.weight(PRIZE_LURE), original.substring(match.start(), match.end()));
            }
        }
        return null;
    }

    private Indicator bankImpersonation(String original, String norm) {
        Matcher match = bankNames.matcher(norm);
        if (!match.find()) return null;
        return new Indicator(BANK_IMPERSONATION, "Possible bank impersonation",
                "The message uses a bank or wallet name together with other warning signs.",
                rules.weight(BANK_IMPERSONATION), original.substring(match.start(), match.end()));
    }

    /** Matches any of the terms as whole words, ignoring upper and lower case. */
    private static Pattern words(List<String> terms) {
        String any = String.join("|", terms.stream().map(Pattern::quote).toList());
        return Pattern.compile("(?<![\\p{L}\\p{N}])(?:" + any + ")(?![\\p{L}\\p{N}])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    private static Pattern phrase(String text) {
        return Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }
}
