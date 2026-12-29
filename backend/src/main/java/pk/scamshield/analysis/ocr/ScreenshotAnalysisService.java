package pk.scamshield.analysis.ocr;

import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import pk.scamshield.analysis.AnalysisResult;
import pk.scamshield.analysis.AnalysisService;
import pk.scamshield.common.ApiException;

/** Coordinates OCR extraction and delegates risk analysis + history saving to AnalysisService. */
@Service
public class ScreenshotAnalysisService {

    private final OcrEngine ocrEngine;
    private final AnalysisService analysisService;

    public ScreenshotAnalysisService(OcrEngine ocrEngine, AnalysisService analysisService) {
        this.ocrEngine = ocrEngine;
        this.analysisService = analysisService;
    }

    public AnalysisResult analyzeScreenshot(MultipartFile file, Long userId) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "E-01",
                    "Please paste a message or upload a screenshot first.");
        }
        if (file.getSize() > ImagePreprocessor.MAX_BYTES) {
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
        String extractedText = ocrEngine.extractText(bytes);
        return analysisService.analyzeWithInputType(extractedText, userId, "SCREENSHOT");
    }
}
