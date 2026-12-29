package pk.scamshield.analysis.ocr;

/** Extracts plain text from an uploaded screenshot image (QA-M-01). */
public interface OcrEngine {
    String extractText(byte[] imageBytes);
}
