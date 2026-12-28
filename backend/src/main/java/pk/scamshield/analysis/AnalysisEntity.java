package pk.scamshield.analysis;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "analysis_history")
public class AnalysisEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "analysis_id")
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "input_type", nullable = false, length = 20)
    private String inputType;

    @Column(name = "extracted_text", nullable = false, columnDefinition = "TEXT")
    private String extractedText;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false, length = 10)
    private RiskLevel riskLevel;

    @Column(name = "score", nullable = false)
    private int score;

    @Column(name = "verdict", nullable = false, length = 30)
    private String verdict;

    @Column(name = "category", length = 100)
    private String category;

    @Convert(converter = IndicatorListConverter.class)
    @Column(name = "indicators", nullable = false, columnDefinition = "LONGTEXT")
    private List<IndicatorDto> indicators;

    @Column(name = "advice", nullable = false, columnDefinition = "TEXT")
    private String advice;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AnalysisEntity() {
    }

    public AnalysisEntity(
            Long userId,
            String inputType,
            String extractedText,
            RiskLevel riskLevel,
            int score,
            String verdict,
            String category,
            List<IndicatorDto> indicators,
            String advice,
            Instant createdAt) {
        this.userId = userId;
        this.inputType = inputType;
        this.extractedText = extractedText;
        this.riskLevel = riskLevel;
        this.score = score;
        this.verdict = verdict;
        this.category = category;
        this.indicators = indicators == null ? List.of() : List.copyOf(indicators);
        this.advice = advice;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getInputType() {
        return inputType;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public int getScore() {
        return score;
    }

    public String getVerdict() {
        return verdict;
    }

    public String getCategory() {
        return category;
    }

    public List<IndicatorDto> getIndicators() {
        return indicators;
    }

    public String getAdvice() {
        return advice;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
