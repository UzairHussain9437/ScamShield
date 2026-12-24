package pk.scamshield.analysis;

/**
 * One reason behind a result (QA-E-01). Every analyzer returns this same shape.
 * "weight" is used for scoring and is not sent to the browser.
 */
public record Indicator(String code, String text, String explanation, int weight, String matchedText) {
}
