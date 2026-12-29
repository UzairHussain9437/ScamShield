package pk.scamshield.analysis.ocr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import pk.scamshield.common.ApiException;

class ImagePreprocessorTest {

    private final ImagePreprocessor preprocessor = new ImagePreprocessor();

    @Test
    void rejectsEmptyUploadWithE01() {
        assertThatThrownBy(() -> preprocessor.validateAndPreprocess(new byte[0]))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException api = (ApiException) ex;
                    assertThat(api.getCode()).isEqualTo("E-01");
                    assertThat(api.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                });
    }

    @Test
    void rejectsNonImageBytesEvenIfDisguisedWithE02() {
        byte[] fake = "not an image file".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> preprocessor.validateAndPreprocess(fake))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-02"));
    }

    @Test
    void rejectsGifMagicBytesWithE02() {
        byte[] gif = "GIF89a\u0001\u0000\u0001\u0000".getBytes(StandardCharsets.ISO_8859_1);
        assertThatThrownBy(() -> preprocessor.validateAndPreprocess(gif))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-02"));
    }

    @Test
    void rejectsOversizedFileWithE03() {
        byte[] tooBig = new byte[ImagePreprocessor.MAX_BYTES + 1];
        tooBig[0] = (byte) 0xFF;
        tooBig[1] = (byte) 0xD8;
        tooBig[2] = (byte) 0xFF;

        assertThatThrownBy(() -> preprocessor.validateAndPreprocess(tooBig))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException api = (ApiException) ex;
                    assertThat(api.getCode()).isEqualTo("E-03");
                    assertThat(api.getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
                });
    }

    @Test
    void acceptsPngAndUpscalesAndAddsWhitePadding() throws Exception {
        byte[] png = makeImage("png", 300, 120, Color.WHITE, Color.BLACK);
        byte[] processed = preprocessor.validateAndPreprocess(png);

        assertThat(ImagePreprocessor.isPng(processed)).isTrue();
        BufferedImage out = ImageIO.read(new ByteArrayInputStream(processed));
        assertThat(out.getType()).isEqualTo(BufferedImage.TYPE_BYTE_GRAY);
        // 300 * 2 + 40px padding = 640, 120 * 2 + 40px padding = 280
        assertThat(out.getWidth()).isEqualTo(640);
        assertThat(out.getHeight()).isEqualTo(280);
        assertThat(new Color(out.getRGB(0, 0)).getRed()).isEqualTo(255);
    }

    @Test
    void acceptsJpegAndInvertsDarkModeBackground() throws Exception {
        byte[] jpg = makeImage("jpg", 400, 200, new Color(18, 22, 28), Color.WHITE);
        byte[] processed = preprocessor.validateAndPreprocess(jpg);

        BufferedImage out = ImageIO.read(new ByteArrayInputStream(processed));
        // Center pixel of dark-mode background should now be light (> 200)
        int centerGray = out.getRGB(out.getWidth() / 2, out.getHeight() / 2) & 0xFF;
        assertThat(centerGray).isGreaterThan(200);
    }

    private static byte[] makeImage(String format, int w, int h, Color bg, Color fg) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(bg);
        g.fillRect(0, 0, w, h);
        g.setColor(fg);
        g.drawString("OTP 4821 http://bit.ly/x", 20, h / 2);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }
}
