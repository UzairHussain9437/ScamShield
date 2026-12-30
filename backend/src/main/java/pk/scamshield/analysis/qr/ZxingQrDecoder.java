package pk.scamshield.analysis.qr;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.Binarizer;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import pk.scamshield.common.ApiException;

/**
 * Decodes QR codes from validated JPG/PNG images using ZXing 3.5.3.
 * Never opens, fetches, or resolves any decoded URL.
 */
@Component
public class ZxingQrDecoder implements QrDecoder {

    public static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_DIMENSION = 6000;
    private static final long MAX_PIXELS = 20_000_000L;

    @Override
    public String decode(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "E-01",
                    "Please paste a message or upload a screenshot first.");
        }
        if (imageBytes.length > MAX_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "E-03",
                    "This image is too large. Please upload a smaller one.");
        }
        if (!isJpeg(imageBytes) && !isPng(imageBytes)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "E-02",
                    "This file type isn't supported. Please upload a JPG or PNG image.");
        }

        BufferedImage decoded = flattenOnWhite(readSafely(imageBytes));
        LuminanceSource source = new BufferedImageLuminanceSource(decoded);

        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.QR_CODE));
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");

        String text = tryDecode(source, new HybridBinarizer(source), hints);
        if (text == null) {
            text = tryDecode(source, new GlobalHistogramBinarizer(source), hints);
        }
        if (text == null) {
            LuminanceSource inverted = source.invert();
            text = tryDecode(inverted, new HybridBinarizer(inverted), hints);
        }
        if (text == null) {
            LuminanceSource inverted = source.invert();
            text = tryDecode(inverted, new GlobalHistogramBinarizer(inverted), hints);
        }

        if (text == null || text.isBlank()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "E-06",
                    "No QR code found. Try again with a clearer image.");
        }
        return text.strip();
    }

    private static String tryDecode(LuminanceSource source, Binarizer binarizer, Map<DecodeHintType, Object> hints) {
        MultiFormatReader reader = new MultiFormatReader();
        try {
            reader.setHints(hints);
            Result result = reader.decodeWithState(new BinaryBitmap(binarizer));
            return result == null ? null : result.getText();
        } catch (NotFoundException ex) {
            return null;
        } finally {
            reader.reset();
        }
    }

    private static BufferedImage readSafely(byte[] rawBytes) {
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

    /** Transparent PNG QR codes decode reliably only when composited over a white background. */
    private static BufferedImage flattenOnWhite(BufferedImage source) {
        BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
            g.drawImage(source, 0, 0, null);
        } finally {
            g.dispose();
        }
        return rgb;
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

    private static ApiException invalidType() {
        return new ApiException(HttpStatus.BAD_REQUEST, "E-02",
                "This file type isn't supported. Please upload a JPG or PNG image.");
    }
}
