package pk.scamshield.analysis.ocr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import pk.scamshield.common.ApiException;

class TesseractOcrEngineTest {

    private final ImagePreprocessor preprocessor = new ImagePreprocessor();

    @Test
    void runsEnglishLstmOcrWithPrimaryPsmAndDeletesTempFile() throws Exception {
        List<List<String>> calls = new ArrayList<>();
        AtomicReference<Path> tempSeen = new AtomicReference<>();

        TesseractOcrEngine engine = new TesseractOcrEngine(
                preprocessor, "tesseract", 6, Duration.ofSeconds(10), (cmd, timeout) -> {
                    calls.add(cmd);
                    tempSeen.set(Path.of(cmd.get(1)));
                    assertThat(Files.exists(tempSeen.get())).isTrue();
                    return "Share your OTP 4821\r\n\r\n\r\nhttp://bit.ly/example   \f";
                });

        String text = engine.extractText(samplePng());

        assertThat(calls).hasSize(1);
        assertThat(calls.getFirst()).contains("-l", "eng", "--oem", "1", "--psm", "6", "user_defined_dpi=300");
        assertThat(text).isEqualTo("Share your OTP 4821\n\nhttp://bit.ly/example");
        assertThat(Files.exists(tempSeen.get())).isFalse();
    }

    @Test
    void retriesWithAlternatePsmWhenPrimaryReturnsTooLittleText() throws Exception {
        List<String> psms = new ArrayList<>();
        TesseractOcrEngine engine = new TesseractOcrEngine(
                preprocessor, "tesseract", 6, Duration.ofSeconds(10), (cmd, timeout) -> {
                    int idx = cmd.indexOf("--psm");
                    String psm = cmd.get(idx + 1);
                    psms.add(psm);
                    return psm.equals("6") ? "Hi" : "Your account will be blocked. Share OTP now.";
                });

        String text = engine.extractText(samplePng());

        assertThat(psms).containsExactly("6", "4");
        assertThat(text).isEqualTo("Your account will be blocked. Share OTP now.");
    }

    @Test
    void throwsE04ForBlankImageWithNoReadableText() throws Exception {
        TesseractOcrEngine engine = new TesseractOcrEngine(
                preprocessor, "tesseract", 6, Duration.ofSeconds(10), (cmd, timeout) -> "   \n  \f ");

        assertThatThrownBy(() -> engine.extractText(samplePng()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException api = (ApiException) ex;
                    assertThat(api.getCode()).isEqualTo("E-04");
                    assertThat(api.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                });
    }

    @Test
    void sanitizesProcessErrorsAndCleansUpTempFile() throws Exception {
        AtomicReference<Path> tempSeen = new AtomicReference<>();
        TesseractOcrEngine engine = new TesseractOcrEngine(
                preprocessor, "tesseract", 6, Duration.ofSeconds(10), (cmd, timeout) -> {
                    tempSeen.set(Path.of(cmd.get(1)));
                    throw new IOException("/secret/server/path/tesseract failed");
                });

        assertThatThrownBy(() -> engine.extractText(samplePng()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException api = (ApiException) ex;
                    assertThat(api.getCode()).isEqualTo("E-07");
                    assertThat(api.getMessage()).doesNotContain("/secret/server/path");
                });
        assertThat(Files.exists(tempSeen.get())).isFalse();
    }

    @Test
    void throwsSanitizedE07OnTimeout() throws Exception {
        TesseractOcrEngine engine = new TesseractOcrEngine(
                preprocessor, "tesseract", 6, Duration.ofMillis(50), (cmd, timeout) -> {
                    throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "E-07",
                            "Something went wrong on our side. Please try again.");
                });

        assertThatThrownBy(() -> engine.extractText(samplePng()))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getCode()).isEqualTo("E-07"));
    }

    private static byte[] samplePng() throws Exception {
        BufferedImage img = new BufferedImage(120, 60, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 120, 60);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }
}
