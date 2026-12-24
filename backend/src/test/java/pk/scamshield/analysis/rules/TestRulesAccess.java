package pk.scamshield.analysis.rules;

/** Lets tests in other packages use TestRules. */
public final class TestRulesAccess {

    private TestRulesAccess() {
    }

    public static RuleSet load() {
        return TestRules.load();
    }
}
