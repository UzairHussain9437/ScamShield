package pk.scamshield.analysis;

import java.util.List;

/** The JSON answer for every kind of check (docs/architecture.md section 5). */
public record AnalysisResult(
        Long id,                       // set when the check is saved to history (phase 7)
        boolean saved,
        String inputType,              // TEXT, SCREENSHOT, QR, ...
        RiskLevel riskLevel,
        int score,
        String verdict,
        String category,
        Integer aiScore,               // stays null until the BERT model arrives in FYP-II
        List<IndicatorDto> indicators,
        String extractedText,
        String qrContent,
        String advice) {
}
