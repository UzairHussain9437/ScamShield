package pk.scamshield.analysis;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pk.scamshield.analysis.rules.RuleEngine;
import pk.scamshield.common.ResourceNotFoundException;

@Service
public class AnalysisService {

    private final RuleEngine ruleEngine;
    private final RiskScorer scorer;
    private final AnalysisRepository history;

    public AnalysisService(RuleEngine ruleEngine, RiskScorer scorer, AnalysisRepository history) {
        this.ruleEngine = ruleEngine;
        this.scorer = scorer;
        this.history = history;
    }

    /** Checks message text without saving (guest users). */
    public AnalysisResult analyzeText(String text) {
        return analyzeText(text, null);
    }

    /** Checks message text using existing rules, saving to MySQL when a user is logged in. */
    @Transactional
    public AnalysisResult analyzeText(String text, Long userId) {
        return analyzeWithInputType(text, userId, "TEXT");
    }

    /** Shared analysis + persistence pipeline for TEXT and OCR-extracted SCREENSHOT inputs. */
    @Transactional
    public AnalysisResult analyzeWithInputType(String text, Long userId, String inputType) {
        String message = text.strip();
        List<Indicator> indicators = ruleEngine.analyze(message);
        RiskScorer.Scored scored = scorer.score(indicators);
        List<IndicatorDto> indicatorDtos = indicators.stream().map(IndicatorDto::from).toList();

        if (userId == null) {
            return new AnalysisResult(null, false, inputType, scored.level(), scored.score(),
                    scored.level().verdict(), scored.category(), null, indicatorDtos,
                    message, null, scored.advice());
        }

        AnalysisEntity entity = new AnalysisEntity(
                userId,
                inputType,
                message,
                scored.level(),
                scored.score(),
                scored.level().verdict(),
                scored.category(),
                indicatorDtos,
                scored.advice(),
                Instant.now());
        AnalysisEntity saved = history.save(entity);

        return new AnalysisResult(saved.getId(), true, saved.getInputType(), saved.getRiskLevel(),
                saved.getScore(), saved.getVerdict(), saved.getCategory(), null,
                saved.getIndicators(), saved.getExtractedText(), null, saved.getAdvice());
    }

    @Transactional(readOnly = true)
    public List<AnalysisHistoryItem> getHistory(Long userId) {
        return history.findByUserIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(AnalysisHistoryItem::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AnalysisResult getHistoryItem(Long id, Long userId) {
        AnalysisEntity entity = history.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("We could not find this check. It may have been deleted."));
        boolean isQr = "QR".equals(entity.getInputType());
        return new AnalysisResult(entity.getId(), true, entity.getInputType(), entity.getRiskLevel(),
                entity.getScore(), entity.getVerdict(), entity.getCategory(), null,
                entity.getIndicators(), isQr ? null : entity.getExtractedText(),
                isQr ? entity.getExtractedText() : null, entity.getAdvice());
    }

    @Transactional
    public void deleteHistoryItem(Long id, Long userId) {
        AnalysisEntity entity = history.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("We could not find this check. It may have been deleted."));
        history.delete(entity);
    }
}
