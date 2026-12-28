package pk.scamshield.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import pk.scamshield.analysis.rules.RuleEngine;
import pk.scamshield.common.ResourceNotFoundException;

class AnalysisServiceHistoryTest {

    private RuleEngine ruleEngine;
    private RiskScorer scorer;
    private AnalysisRepository repository;
    private AnalysisService service;

    @BeforeEach
    void setUp() {
        ruleEngine = mock(RuleEngine.class);
        scorer = mock(RiskScorer.class);
        repository = mock(AnalysisRepository.class);
        service = new AnalysisService(ruleEngine, scorer, repository);
    }

    @Test
    void authenticatedTextAnalysisSavesAndReturnsIdAndSavedTrue() throws Exception {
        Indicator indicator = new Indicator("OTP_REQUEST", "OTP requested", "Banks never ask for OTP.", 40, "Share your OTP");
        when(ruleEngine.analyze("Share your OTP")).thenReturn(List.of(indicator));
        when(scorer.score(List.of(indicator)))
                .thenReturn(new RiskScorer.Scored(80, RiskLevel.HIGH, "OTP phishing", "Do not reply."));
        when(repository.save(any(AnalysisEntity.class))).thenAnswer(inv -> {
            AnalysisEntity entity = inv.getArgument(0);
            setId(entity, 42L);
            return entity;
        });

        AnalysisResult result = service.analyzeText("  Share your OTP  ", 7L);

        ArgumentCaptor<AnalysisEntity> captor = ArgumentCaptor.forClass(AnalysisEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(7L);
        assertThat(captor.getValue().getExtractedText()).isEqualTo("Share your OTP");
        assertThat(captor.getValue().getScore()).isEqualTo(80);
        assertThat(captor.getValue().getRiskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(captor.getValue().getVerdict()).isEqualTo("SCAM");
        assertThat(captor.getValue().getCategory()).isEqualTo("OTP phishing");
        assertThat(captor.getValue().getCreatedAt()).isNotNull();

        assertThat(result.id()).isEqualTo(42L);
        assertThat(result.saved()).isTrue();
    }

    @Test
    void guestTextAnalysisDoesNotSave() {
        when(ruleEngine.analyze("Hello")).thenReturn(List.of());
        when(scorer.score(List.of()))
                .thenReturn(new RiskScorer.Scored(0, RiskLevel.LOW, null, "Stay careful."));

        AnalysisResult result = service.analyzeText("Hello", null);

        verify(repository, never()).save(any());
        assertThat(result.id()).isNull();
        assertThat(result.saved()).isFalse();
    }

    @Test
    void getHistoryReturnsOnlyLoggedInUsersRecordsNewestFirst() throws Exception {
        AnalysisEntity row = new AnalysisEntity(
                7L, "TEXT", "Test message", RiskLevel.LOW, 0, "NO_STRONG_SIGNS",
                null, List.of(), "Stay careful.", Instant.now());
        setId(row, 10L);
        when(repository.findByUserIdOrderByCreatedAtDescIdDesc(7L)).thenReturn(List.of(row));

        List<AnalysisHistoryItem> items = service.getHistory(7L);

        assertThat(items).hasSize(1);
        assertThat(items.getFirst().id()).isEqualTo(10L);
        verify(repository).findByUserIdOrderByCreatedAtDescIdDesc(7L);
    }

    @Test
    void getHistoryItemRejectsOtherUsersRecord() {
        when(repository.findByIdAndUserId(10L, 99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getHistoryItem(10L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteHistoryItemRejectsOtherUsersRecord() {
        when(repository.findByIdAndUserId(10L, 99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteHistoryItem(10L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).delete(any());
    }

    private static void setId(AnalysisEntity entity, Long id) throws Exception {
        Field field = AnalysisEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
