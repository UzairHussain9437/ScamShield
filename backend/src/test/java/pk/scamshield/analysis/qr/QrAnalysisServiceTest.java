package pk.scamshield.analysis.qr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import pk.scamshield.analysis.AnalysisEntity;
import pk.scamshield.analysis.AnalysisRepository;
import pk.scamshield.analysis.AnalysisResult;
import pk.scamshield.analysis.RiskLevel;
import pk.scamshield.analysis.RiskScorer;
import pk.scamshield.analysis.rules.RuleEngine;
import pk.scamshield.analysis.rules.RuleSet;
import pk.scamshield.analysis.rules.TestRulesAccess;
import pk.scamshield.analysis.rules.UrlChecker;
import pk.scamshield.common.ApiException;

class QrAnalysisServiceTest {

    private QrDecoder qrDecoder;
    private AnalysisRepository repository;
    private QrAnalysisService service;

    @BeforeEach
    void setUp() {
        qrDecoder = mock(QrDecoder.class);
        repository = mock(AnalysisRepository.class);
        RuleSet rules = TestRulesAccess.load();
        UrlChecker urlChecker = new UrlChecker(rules);
        RuleEngine ruleEngine = new RuleEngine(rules, urlChecker);
        RiskScorer scorer = new RiskScorer(rules);
        service = new QrAnalysisService(qrDecoder, ruleEngine, urlChecker, scorer, repository);
    }

    @Test
    void authenticatedMaliciousQrUrlFlagsHighAndSavesAsQrType() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "qr.png", "image/png", new byte[] {1, 2, 3});
        String payload = "http://daraz-win-pk.example/claim-reward?user=0000";
        when(qrDecoder.decode(any())).thenReturn(payload);
        when(repository.save(any(AnalysisEntity.class))).thenAnswer(inv -> {
            AnalysisEntity entity = inv.getArgument(0);
            Field idField = AnalysisEntity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, 55L);
            return entity;
        });

        AnalysisResult result = service.analyzeQr(file, 7L);

        ArgumentCaptor<AnalysisEntity> captor = ArgumentCaptor.forClass(AnalysisEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getInputType()).isEqualTo("QR");
        assertThat(captor.getValue().getUserId()).isEqualTo(7L);
        assertThat(captor.getValue().getExtractedText()).isEqualTo(payload);

        assertThat(result.id()).isEqualTo(55L);
        assertThat(result.saved()).isTrue();
        assertThat(result.inputType()).isEqualTo("QR");
        assertThat(result.qrContent()).isEqualTo(payload);
        assertThat(result.extractedText()).isNull();
        assertThat(result.riskLevel()).isIn(RiskLevel.MEDIUM, RiskLevel.HIGH);
        assertThat(result.indicators()).isNotEmpty();
    }

    @Test
    void guestCleanQrUrlReturnsLowWithoutSaving() {
        MockMultipartFile file = new MockMultipartFile("file", "menu.png", "image/png", new byte[] {1, 2, 3});
        String payload = "https://menu.example/table-5";
        when(qrDecoder.decode(any())).thenReturn(payload);

        AnalysisResult result = service.analyzeQr(file, null);

        verify(repository, never()).save(any());
        assertThat(result.id()).isNull();
        assertThat(result.saved()).isFalse();
        assertThat(result.inputType()).isEqualTo("QR");
        assertThat(result.qrContent()).isEqualTo(payload);
        assertThat(result.riskLevel()).isEqualTo(RiskLevel.LOW);
    }

    @Test
    void nonUrlPhishingTextInQrIsCheckedByRuleEngine() {
        MockMultipartFile file = new MockMultipartFile("file", "otp.png", "image/png", new byte[] {1, 2, 3});
        String payload = "Share your OTP now or your account will be blocked";
        when(qrDecoder.decode(any())).thenReturn(payload);

        AnalysisResult result = service.analyzeQr(file, null);

        assertThat(result.riskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(result.indicators()).isNotEmpty();
    }

    @Test
    void noQrFoundPropagatesE06WithoutSaving() {
        MockMultipartFile file = new MockMultipartFile("file", "noqr.png", "image/png", new byte[] {1, 2, 3});
        when(qrDecoder.decode(any()))
                .thenThrow(new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "E-06",
                        "No QR code found. Try again with a clearer image."));

        assertThatThrownBy(() -> service.analyzeQr(file, 7L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-06"));
        verify(repository, never()).save(any());
    }

    @Test
    void emptyUploadThrowsE01WithoutDecoding() {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        assertThatThrownBy(() -> service.analyzeQr(empty, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-01"));
        verify(qrDecoder, never()).decode(any());
    }

    @Test
    void oversizedUploadThrowsE03WithoutDecoding() {
        MockMultipartFile big = new MockMultipartFile(
                "file", "big.png", "image/png", new byte[ZxingQrDecoder.MAX_BYTES + 1]);
        assertThatThrownBy(() -> service.analyzeQr(big, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-03"));
        verify(qrDecoder, never()).decode(any());
    }
}
