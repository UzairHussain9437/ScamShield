package pk.scamshield.analysis.ocr;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import pk.scamshield.common.ApiException;

/**
 * Validates JPG/PNG screenshot uploads (magic bytes, size, dimensions) and
 * preprocesses them to lossless grayscale PNG tuned for Tesseract 5 LSTM OCR.
 */
@Component
public class ImagePreprocessor {

    public static final int MAX_BYTES = 5 * 1024 * 1024;
    static final int MAX_DIMENSION = 6000;
    static final long MAX_PIXELS = 20_000_000L;
    private static final int UPSCALE_TARGET_WIDTH = 1200;
    private static final int MAX_SCALED_WIDTH = 2600;
    private static final int MAX_SCALED_HEIGHT = 4000;
    private static final int PADDING_PX = 20;

    public byte[] validateAndPreprocess(byte[] rawBytes) {
        if (rawBytes == null || rawBytes.length == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "E-01",
                    "Please paste a message or upload a screenshot first.");
        }
        if (rawBytes.length > MAX_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "E-03",
                    "This image is too large. Please upload a smaller one.");
        }
        if (!isJpeg(rawBytes) && !isPng(rawBytes)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "E-02",
                    "This file type isn't supported. Please upload a JPG or PNG image.");
        }

        BufferedImage decoded = decodeSafely(rawBytes);
        BufferedImage gray = toWhiteBackedGrayscale(decoded);
        invertIfDarkMode(gray);
        stretchContrast(gray);
        BufferedImage scaled = upscaleIfSmall(gray);
        BufferedImage padded = addWhitePadding(scaled, PADDING_PX);

        return encodePng(padded);
    }

    static boolean isJpeg(byte[] bytes) {
        return bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
    }

    static boolean isPng(byte[] bytes) {
        return bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && (bytes[1] & 0xFF) == 0x50
                && (bytes[2] & 0xFF) == 0x4E
                && (bytes[3] & 0xFF) == 0x47
                && (bytes[4] & 0xFF) == 0x0D
                && (bytes[5] & 0xFF) == 0x0A
                && (bytes[6] & 0xFF) == 0x1A
                && (bytes[7] & 0xFF) == 0x0A;
    }

    private BufferedImage decodeSafely(byte[] rawBytes) {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(rawBytes))) {
            if (iis == null) {
                throw invalidType();
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw invalidType();
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0) {
                    throw invalidType();
                }
                if (width > MAX_DIMENSION || height > MAX_DIMENSION || ((long) width * height) > MAX_PIXELS) {
                    throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "E-03",
                            "This image is too large. Please upload a smaller one.");
                }
                BufferedImage image = reader.read(0);
                if (image == null) {
                    throw invalidType();
                }
                return image;
            } finally {
                reader.dispose();
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw invalidType();
        }
    }

    private static BufferedImage toWhiteBackedGrayscale(BufferedImage source) {
        BufferedImage gray = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gray.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, gray.getWidth(), gray.getHeight());
            g.drawImage(source, 0, 0, null);
        } finally {
            g.dispose();
        }
        return gray;
    }

    private static void invertIfDarkMode(BufferedImage gray) {
        byte[] pixels = ((DataBufferByte) gray.getRaster().getDataBuffer()).getData();
        if (pixels.length == 0) {
            return;
        }
        long sum = 0;
        for (byte p : pixels) {
            sum += (p & 0xFF);
        }
        double mean = (double) sum / pixels.length;
        if (mean < 128.0) {
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = (byte) (255 - (pixels[i] & 0xFF));
            }
        }
    }

    /** Gentle percentile contrast stretch so faint bubbles/timestamps sharpen without breaking URL glyphs. */
    private static void stretchContrast(BufferedImage gray) {
        byte[] pixels = ((DataBufferByte) gray.getRaster().getDataBuffer()).getData();
        if (pixels.length == 0) {
            return;
        }
        int[] hist = new int[256];
        for (byte p : pixels) {
            hist[p & 0xFF]++;
        }
        int lowTarget = (int) (pixels.length * 0.02);
        int highTarget = (int) (pixels.length * 0.98);
        int low = findPercentile(hist, lowTarget);
        int high = findPercentile(hist, highTarget);
        int range = high - low;
        if (range <= 16) {
            return;
        }
        for (int i = 0; i < pixels.length; i++) {
            int val = pixels[i] & 0xFF;
            int stretched = (val - low) * 255 / range;
            if (stretched < 0) stretched = 0;
            else if (stretched > 255) stretched = 255;
            pixels[i] = (byte) stretched;
        }
    }

    private static int findPercentile(int[] hist, int targetCount) {
        int cumulative = 0;
        for (int i = 0; i < hist.length; i++) {
            cumulative += hist[i];
            if (cumulative >= targetCount) {
                return i;
            }
        }
        return 255;
    }

    private static BufferedImage upscaleIfSmall(BufferedImage gray) {
        int w = gray.getWidth();
        int h = gray.getHeight();
        if (w >= UPSCALE_TARGET_WIDTH) {
            return gray;
        }
        double scale = Math.min(2.0, (double) MAX_SCALED_WIDTH / w);
        if (h * scale > MAX_SCALED_HEIGHT) {
            scale = (double) MAX_SCALED_HEIGHT / h;
        }
        if (scale <= 1.05) {
            return gray;
        }
        int newW = Math.max(1, (int) Math.round(w * scale));
        int newH = Math.max(1, (int) Math.round(h * scale));
        BufferedImage scaled = new BufferedImage(newW, newH, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = scaled.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(gray, 0, 0, newW, newH, null);
        } finally {
            g.dispose();
        }
        return scaled;
    }

    private static BufferedImage addWhitePadding(BufferedImage image, int pad) {
        BufferedImage padded = new BufferedImage(
                image.getWidth() + pad * 2,
                image.getHeight() + pad * 2,
                BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = padded.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, padded.getWidth(), padded.getHeight());
            g.drawImage(image, pad, pad, null);
        } finally {
            g.dispose();
        }
        return padded;
    }

    private static byte[] encodePng(BufferedImage image) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (!ImageIO.write(image, "png", out)) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "E-07",
                        "Something went wrong on our side. Please try again.");
            }
            return out.toByteArray();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "E-07",
                    "Something went wrong on our side. Please try again.");
        }
    }

    private static ApiException invalidType() {
        return new ApiException(HttpStatus.BAD_REQUEST, "E-02",
                "This file type isn't supported. Please upload a JPG or PNG image.");
    }
}
