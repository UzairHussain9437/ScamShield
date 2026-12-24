package pk.scamshield.analysis;

public enum RiskLevel {
    LOW("NO_STRONG_SIGNS"),   // SR-02: never "safe"
    MEDIUM("SUSPICIOUS"),
    HIGH("SCAM");

    private final String verdict;

    RiskLevel(String verdict) {
        this.verdict = verdict;
    }

    public String verdict() {
        return verdict;
    }
}
