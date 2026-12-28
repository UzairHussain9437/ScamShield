package pk.scamshield.analysis;

import java.time.Instant;
import java.util.List;

/** History item DTO returned by GET /api/analyses/history. */
public record AnalysisHistoryItem(
        Long id,
        String inputType,
        String title,
        String extractedText,
        RiskLevel riskLevel,
        int score,
        String verdict,
        String category,
        List<IndicatorDto> indicators,
        String advice,
        Instant createdAt) {

    public static AnalysisHistoryItem from(AnalysisEntity entity) {
        String text = entity.getExtractedText() == null ? "" : entity.getExtractedText();
        String title = text.length() > 48 ? text.substring(0, 48) + "…" : text;
        return new AnalysisHistoryItem(
                entity.getId(),
                entity.getInputType(),
                title,
                text,
                entity.getRiskLevel(),
                entity.getScore(),
                entity.getVerdict(),
                entity.getCategory(),
                entity.getIndicators() == null ? List.of() : entity.getIndicators(),
                entity.getAdvice(),
                entity.getCreatedAt());
    }
}
