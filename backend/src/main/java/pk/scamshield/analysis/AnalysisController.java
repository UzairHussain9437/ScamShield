package pk.scamshield.analysis;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pk.scamshield.auth.InvalidCredentialsException;

@RestController
@RequestMapping("/api/analyses")
public class AnalysisController {

    private final AnalysisService service;

    public AnalysisController(AnalysisService service) {
        this.service = service;
    }

    @PostMapping("/text")
    public AnalysisResult text(@Valid @RequestBody TextRequest body, Authentication authentication) {
        Long userId = (authentication != null && authentication.getPrincipal() instanceof Long id) ? id : null;
        return service.analyzeText(body.text(), userId); // the message text is never logged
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

    private static Long requireUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Long id)) {
            throw new InvalidCredentialsException();
        }
        return id;
    }
}
