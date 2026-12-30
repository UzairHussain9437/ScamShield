package pk.scamshield.analysis.qr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageConfig;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import pk.scamshield.common.ApiException;

class ZxingQrDecoderTest {

    private final ZxingQrDecoder decoder = new ZxingQrDecoder();

    @Test
    void decodesStandardPngQrCode() throws Exception {
        String payload = "https://example.com/verify?id=42";
        byte[] png = makeQr("png", payload, new MatrixToImageConfig(0xFF000000, 0xFFFFFFFF));

        assertThat(decoder.decode(png)).isEqualTo(payload);
    }

    @Test
    void decodesStandardJpegQrCode() throws Exception {
        String payload = "http://bit.ly/example-qr";
        byte[] jpg = makeQr("jpg", payload, new MatrixToImageConfig(0xFF000000, 0xFFFFFFFF));

        assertThat(decoder.decode(jpg)).isEqualTo(payload);
    }

    @Test
    void decodesInvertedDarkBackgroundQrCode() throws Exception {
        String payload = "https://menu.example/table-9";
        byte[] png = makeQr("png", payload, new MatrixToImageConfig(0xFFFFFFFF, 0xFF101828));

        assertThat(decoder.decode(png)).isEqualTo(payload);
    }

    @Test
    void throwsE06WhenImageContainsNoQrCode() throws Exception {
        BufferedImage blank = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = blank.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 200, 200);
        g.setColor(Color.BLUE);
        g.fillOval(50, 50, 100, 100);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(blank, "png", out);

        assertThatThrownBy(() -> decoder.decode(out.toByteArray()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException api = (ApiException) ex;
                    assertThat(api.getCode()).isEqualTo("E-06");
                    assertThat(api.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                });
    }

    @Test
    void rejectsEmptyUploadWithE01() {
        assertThatThrownBy(() -> decoder.decode(new byte[0]))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-01"));
    }

    @Test
    void rejectsNonImageBytesWithE02() {
        byte[] fake = "not a qr image".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> decoder.decode(fake))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-02"));
    }

    @Test
    void rejectsOversizedFileWithE03() {
        byte[] big = new byte[ZxingQrDecoder.MAX_BYTES + 1];
        big[0] = (byte) 0xFF;
        big[1] = (byte) 0xD8;
        big[2] = (byte) 0xFF;

        assertThatThrownBy(() -> decoder.decode(big))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-03"));
    }

    private static byte[] makeQr(String format, String text, MatrixToImageConfig config) throws Exception {
        BitMatrix matrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 260, 260);
        BufferedImage image = MatrixToImageWriter.toBufferedImage(matrix, config);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, format, out);
        return out.toByteArray();
    }
}
