package pk.scamshield.analysis.qr;

/** Decodes QR code text content from an uploaded image (QA-M-01). */
public interface QrDecoder {
    String decode(byte[] imageBytes);
}
