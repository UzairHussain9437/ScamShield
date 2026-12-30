package pk.scamshield.analysis.qr;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pk.scamshield.analysis.AnalysisEntity;
import pk.scamshield.analysis.AnalysisRepository;
import pk.scamshield.analysis.AnalysisResult;
import pk.scamshield.analysis.Indicator;
import pk.scamshield.analysis.IndicatorDto;
import pk.scamshield.analysis.RiskScorer;
import pk.scamshield.analysis.rules.RuleEngine;
import pk.scamshield.analysis.rules.UrlChecker;
import pk.scamshield.common.ApiException;

/**
 * Decodes QR images with ZXing and analyzes the decoded content using the existing
 * RuleEngine, UrlChecker, and RiskScorer. Saves to MySQL only for authenticated users.
 */
@Service
public class QrAnalysisService {

    private static final int MAX_CONTENT_LENGTH = 2000;

    private final QrDecoder qrDecoder;
    private final RuleEngine ruleEngine;
    private final UrlChecker urlChecker;
    private final RiskScorer riskScorer;
    private final AnalysisRepository history;

    public QrAnalysisService(
            QrDecoder qrDecoder,
            RuleEngine ruleEngine,
            UrlChecker urlChecker,
            RiskScorer riskScorer,
            AnalysisRepository history) {
        this.qrDecoder = qrDecoder;
        this.ruleEngine = ruleEngine;
        this.urlChecker = urlChecker;
        this.riskScorer = riskScorer;
        this.history = history;
    }

    @Transactional
    public AnalysisResult analyzeQr(MultipartFile file, Long userId) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "E-01",
                    "Please paste a message or upload a screenshot first.");
        }
        if (file.getSize() > ZxingQrDecoder.MAX_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "E-03",
                    "This image is too large. Please upload a smaller one.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "E-07",
                    "Something went wrong on our side. Please try again.");
        }

        String rawContent = qrDecoder.decode(bytes);
        String content = rawContent.length() > MAX_CONTENT_LENGTH
                ? rawContent.substring(0, MAX_CONTENT_LENGTH).stripTrailing()
                : rawContent;

        List<Indicator> indicators = new ArrayList<>(ruleEngine.analyze(content));
        if (urlChecker.findLinks(content).isEmpty() && looksLikeBareUrl(content)) {
            indicators.addAll(urlChecker.check(content));
        }

        RiskScorer.Scored scored = riskScorer.score(indicators);
        List<IndicatorDto> indicatorDtos = indicators.stream()
                .map(i -> new IndicatorDto(i.code(), i.text(), i.explanation(), i.matchedText()))
                .toList();

        if (userId == null) {
            return new AnalysisResult(null, false, "QR", scored.level(), scored.score(),
                    scored.level().verdict(), scored.category(), null, indicatorDtos,
                    null, content, scored.advice());
        }

        AnalysisEntity entity = new AnalysisEntity(
                userId,
                "QR",
                content,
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
                saved.getIndicators(), null, saved.getExtractedText(), saved.getAdvice());
    }

    private static boolean looksLikeBareUrl(String text) {
        return !text.isBlank()
                && !text.chars().anyMatch(Character::isWhitespace)
                && (text.contains(".") || text.contains("://"));
    }
}
