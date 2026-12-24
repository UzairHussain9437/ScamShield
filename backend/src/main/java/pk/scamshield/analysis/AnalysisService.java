package pk.scamshield.analysis;

import java.util.List;
import org.springframework.stereotype.Service;
import pk.scamshield.analysis.rules.RuleEngine;

@Service
public class AnalysisService {

    private final RuleEngine ruleEngine;
    private final RiskScorer scorer;

    public AnalysisService(RuleEngine ruleEngine, RiskScorer scorer) {
        this.ruleEngine = ruleEngine;
        this.scorer = scorer;
    }

    /** Checks message text. Saving to history is added in phase 7, so "saved" is false for now. */
    public AnalysisResult analyzeText(String text) {
        String message = text.strip();
        List<Indicator> indicators = ruleEngine.analyze(message);
        RiskScorer.Scored scored = scorer.score(indicators);
        return new AnalysisResult(null, false, "TEXT", scored.level(), scored.score(), scored.level().verdict(),
                scored.category(), null, indicators.stream().map(IndicatorDto::from).toList(),
                message, null, scored.advice());
    }
}
