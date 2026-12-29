package pk.scamshield.analysis.ocr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import pk.scamshield.analysis.AnalysisEntity;
import pk.scamshield.analysis.AnalysisRepository;
import pk.scamshield.analysis.AnalysisResult;
import pk.scamshield.analysis.AnalysisService;
import pk.scamshield.analysis.Indicator;
import pk.scamshield.analysis.RiskLevel;
import pk.scamshield.analysis.RiskScorer;
import pk.scamshield.analysis.rules.RuleEngine;
import pk.scamshield.common.ApiException;

class ScreenshotAnalysisServiceTest {

    private OcrEngine ocrEngine;
    private RuleEngine ruleEngine;
    private RiskScorer scorer;
    private AnalysisRepository repository;
    private ScreenshotAnalysisService service;

    @BeforeEach
    void setUp() {
        ocrEngine = mock(OcrEngine.class);
        ruleEngine = mock(RuleEngine.class);
        scorer = mock(RiskScorer.class);
        repository = mock(AnalysisRepository.class);
        AnalysisService analysisService = new AnalysisService(ruleEngine, scorer, repository);
        service = new ScreenshotAnalysisService(ocrEngine, analysisService);
    }

    @Test
    void authenticatedScreenshotSavesWithScreenshotInputTypeAndRealId() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "sms.png", "image/png", new byte[] {1, 2, 3});
        String extracted = "Share your OTP now: http://bit.ly/example";
        Indicator otp = new Indicator("OTP_REQUEST", "OTP requested", "Banks never ask for OTP.", 40, "Share your OTP");

        when(ocrEngine.extractText(any())).thenReturn(extracted);
        when(ruleEngine.analyze(extracted)).thenReturn(List.of(otp));
        when(scorer.score(List.of(otp)))
                .thenReturn(new RiskScorer.Scored(70, RiskLevel.HIGH, "OTP phishing", "Do not reply."));
        when(repository.save(any(AnalysisEntity.class))).thenAnswer(inv -> {
            AnalysisEntity entity = inv.getArgument(0);
            Field idField = AnalysisEntity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, 99L);
            return entity;
        });

        AnalysisResult result = service.analyzeScreenshot(file, 5L);

        ArgumentCaptor<AnalysisEntity> captor = ArgumentCaptor.forClass(AnalysisEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getInputType()).isEqualTo("SCREENSHOT");
        assertThat(captor.getValue().getUserId()).isEqualTo(5L);
        assertThat(captor.getValue().getExtractedText()).isEqualTo(extracted);

        assertThat(result.id()).isEqualTo(99L);
        assertThat(result.saved()).isTrue();
        assertThat(result.inputType()).isEqualTo("SCREENSHOT");
        assertThat(result.riskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(result.extractedText()).isEqualTo(extracted);
    }

    @Test
    void guestScreenshotReturnsResultWithoutSaving() {
        MockMultipartFile file = new MockMultipartFile("file", "msg.png", "image/png", new byte[] {1, 2, 3});
        when(ocrEngine.extractText(any())).thenReturn("Hello, see you at 5pm.");
        when(ruleEngine.analyze("Hello, see you at 5pm.")).thenReturn(List.of());
        when(scorer.score(List.of()))
                .thenReturn(new RiskScorer.Scored(0, RiskLevel.LOW, null, "Stay careful."));

        AnalysisResult result = service.analyzeScreenshot(file, null);

        verify(repository, never()).save(any());
        assertThat(result.id()).isNull();
        assertThat(result.saved()).isFalse();
        assertThat(result.inputType()).isEqualTo("SCREENSHOT");
    }

    @Test
    void emptyUploadThrowsE01WithoutCallingOcr() {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        assertThatThrownBy(() -> service.analyzeScreenshot(empty, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-01"));
        verify(ocrEngine, never()).extractText(any());
    }

    @Test
    void oversizedUploadThrowsE03WithoutCallingOcr() {
        MockMultipartFile big = new MockMultipartFile(
                "file", "big.png", "image/png", new byte[ImagePreprocessor.MAX_BYTES + 1]);
        assertThatThrownBy(() -> service.analyzeScreenshot(big, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-03"));
        verify(ocrEngine, never()).extractText(any());
    }

    @Test
    void blankScreenshotPropagatesE04WithoutSaving() {
        MockMultipartFile file = new MockMultipartFile("file", "blank.png", "image/png", new byte[] {1, 2, 3});
        when(ocrEngine.extractText(any()))
                .thenThrow(new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "E-04",
                        "Try a clearer screenshot. We couldn't read text in this image."));

        assertThatThrownBy(() -> service.analyzeScreenshot(file, 5L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-04"));
        verify(repository, never()).save(any());
    }
}
