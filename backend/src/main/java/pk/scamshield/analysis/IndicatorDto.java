package pk.scamshield.analysis;

/** What the browser receives for each reason. */
public record IndicatorDto(String code, String text, String explanation, String matchedText) {
    static IndicatorDto from(Indicator indicator) {
        return new IndicatorDto(indicator.code(), indicator.text(), indicator.explanation(), indicator.matchedText());
    }
}
