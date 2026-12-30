package pk.scamshield.analysis;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pk.scamshield.analysis.ocr.ScreenshotAnalysisService;
import pk.scamshield.analysis.qr.QrAnalysisService;
import pk.scamshield.auth.InvalidCredentialsException;

@RestController
@RequestMapping("/api/analyses")
public class AnalysisController {

    private final AnalysisService service;
    private final ScreenshotAnalysisService screenshotService;
    private final QrAnalysisService qrService;

    public AnalysisController(
            AnalysisService service,
            ScreenshotAnalysisService screenshotService,
            QrAnalysisService qrService) {
        this.service = service;
        this.screenshotService = screenshotService;
        this.qrService = qrService;
    }

    @PostMapping("/text")
    public AnalysisResult text(@Valid @RequestBody TextRequest body, Authentication authentication) {
        return service.analyzeText(body.text(), optionalUserId(authentication)); // the message text is never logged
    }

    @PostMapping(value = "/screenshot", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AnalysisResult screenshot(
            @RequestPart(value = "file", required = false) MultipartFile file,
            Authentication authentication) {
        return screenshotService.analyzeScreenshot(file, optionalUserId(authentication));
    }

    @PostMapping(value = "/qr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AnalysisResult qr(
            @RequestPart(value = "file", required = false) MultipartFile file,
            Authentication authentication) {
        return qrService.analyzeQr(file, optionalUserId(authentication));
    }

    @GetMapping("/history")
    public List<AnalysisHistoryItem> history(Authentication authentication) {
        return service.getHistory(requireUserId(authentication));
    }

    @GetMapping("/history/{id}")
    public AnalysisResult historyItem(@PathVariable Long id, Authentication authentication) {
        return service.getHistoryItem(id, requireUserId(authentication));
    }

    @DeleteMapping("/history/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHistoryItem(@PathVariable Long id, Authentication authentication) {
        service.deleteHistoryItem(id, requireUserId(authentication));
    }

    private static Long optionalUserId(Authentication authentication) {
        return (authentication != null && authentication.getPrincipal() instanceof Long id) ? id : null;
    }

    private static Long requireUserId(Authentication authentication) {
        Long id = optionalUserId(authentication);
        if (id == null) {
            throw new InvalidCredentialsException();
        }
        return id;
    }
}
