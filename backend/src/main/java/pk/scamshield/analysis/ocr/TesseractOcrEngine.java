package pk.scamshield.analysis.ocr;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import pk.scamshield.common.ApiException;

/**
 * Runs the installed Tesseract 5 CLI through ProcessBuilder with English LSTM OCR (OEM 1).
 * Never exposes server paths, stderr output, or uploaded image content to callers.
 */
@Service
public class TesseractOcrEngine implements OcrEngine {

    private static final int MAX_TEXT_LENGTH = 2000;
    private static final int MIN_READABLE_CHARS = 12;

    @FunctionalInterface
    interface CommandRunner {
        String run(List<String> command, Duration timeout) throws IOException, InterruptedException;
    }

    private final ImagePreprocessor preprocessor;
    private final String tesseractCommand;
    private final int primaryPsm;
    private final Duration timeout;
    private final CommandRunner runner;

    @Autowired
    public TesseractOcrEngine(
            ImagePreprocessor preprocessor,
            @Value("${scamshield.ocr.command:tesseract}") String tesseractCommand,
            @Value("${scamshield.ocr.psm:6}") int primaryPsm,
            @Value("${scamshield.ocr.timeout-seconds:15}") long timeoutSeconds) {
        this(preprocessor, tesseractCommand, sanitizePsm(primaryPsm),
                Duration.ofSeconds(Math.max(1, timeoutSeconds)), TesseractOcrEngine::executeProcess);
    }

    TesseractOcrEngine(
            ImagePreprocessor preprocessor,
            String tesseractCommand,
            int primaryPsm,
            Duration timeout,
            CommandRunner runner) {
        this.preprocessor = preprocessor;
        this.tesseractCommand = tesseractCommand;
        this.primaryPsm = sanitizePsm(primaryPsm);
        this.timeout = timeout;
        this.runner = runner;
    }

    @Override
    public String extractText(byte[] imageBytes) {
        byte[] preprocessedPng = preprocessor.validateAndPreprocess(imageBytes);
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile("ss-ocr-", ".png");
            Files.write(tempFile, preprocessedPng);

            String primaryText = normalize(runTesseract(tempFile, primaryPsm));
            String result = primaryText;

            // Retry once with the alternate screenshot layout mode (PSM 4 <-> 6) if the first pass found little text.
            if (countAlphaNumeric(primaryText) < MIN_READABLE_CHARS) {
                int alternatePsm = (primaryPsm == 6) ? 4 : 6;
                String altText = normalize(runTesseract(tempFile, alternatePsm));
                if (countAlphaNumeric(altText) > countAlphaNumeric(primaryText)) {
                    result = altText;
                }
            }

            if (countAlphaNumeric(result) < 2) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "E-04",
                        "Try a clearer screenshot. We couldn't read text in this image.");
            }
            return truncateSafely(result, MAX_TEXT_LENGTH);
        } catch (ApiException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw ocrFailure();
        } catch (IOException ex) {
            throw ocrFailure();
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                    // Best-effort cleanup of temp image file.
                }
            }
        }
    }

    private String runTesseract(Path imagePath, int psm) throws IOException, InterruptedException {
        List<String> command = List.of(
                tesseractCommand,
                imagePath.toAbsolutePath().toString(),
                "stdout",
                "-l", "eng",
                "--oem", "1",
                "--psm", String.valueOf(psm),
                "-c", "user_defined_dpi=300",
                "-c", "preserve_interword_spaces=0");
        return runner.run(command, timeout);
    }

    static String executeProcess(List<String> command, Duration timeout) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(false);
        Process process = pb.start();

        // Drain stdout and stderr concurrently to avoid pipe deadlocks.
        AtomicReference<byte[]> outRef = new AtomicReference<>(new byte[0]);
        Thread stdoutReader = new Thread(() -> outRef.set(readQuietly(process.getInputStream())));
        Thread stderrReader = new Thread(() -> readQuietly(process.getErrorStream()));
        stdoutReader.setDaemon(true);
        stderrReader.setDaemon(true);
        stdoutReader.start();
        stderrReader.start();

        boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        if (!finished) {
            process.destroyForcibly();
            stdoutReader.join(500);
            stderrReader.join(500);
            throw ocrFailure();
        }
        stdoutReader.join(2000);
        stderrReader.join(2000);

        if (process.exitValue() != 0) {
            throw ocrFailure();
        }
        return new String(outRef.get(), StandardCharsets.UTF_8);
    }

    private static byte[] readQuietly(InputStream in) {
        try (in) {
            return in.readAllBytes();
        } catch (IOException ex) {
            return new byte[0];
        }
    }

    static String normalize(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String text = raw.replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace("\f", "")
                .replaceAll("[ \\t]+\\n", "\n")
                .replaceAll("\\n{3,}", "\n\n")
                .strip();
        return text;
    }

    private static int countAlphaNumeric(String text) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (Character.isLetterOrDigit(text.charAt(i))) {
                count++;
            }
        }
        return count;
    }

    private static String truncateSafely(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength).stripTrailing();
    }

    private static int sanitizePsm(int psm) {
        return (psm == 4 || psm == 6) ? psm : 6;
    }

    private static ApiException ocrFailure() {
        return new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "E-07",
                "Something went wrong on our side. Please try again.");
    }
}
