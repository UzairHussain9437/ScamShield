package pk.scamshield.config;

import java.util.Map;
import org.springframework.beans.factory.config.YamlMapFactoryBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import pk.scamshield.analysis.RiskScorer;
import pk.scamshield.analysis.rules.RuleEngine;
import pk.scamshield.analysis.rules.RuleSet;
import pk.scamshield.analysis.rules.UrlChecker;

/** Loads rules.yml once at start-up and builds the analyzers from it. */
@Configuration
public class RulesConfig {

    @Bean
    RuleSet ruleSet() {
        YamlMapFactoryBean yaml = new YamlMapFactoryBean();
        yaml.setResources(new ClassPathResource("rules.yml"));
        Map<String, Object> root = yaml.getObject();
        if (root == null) throw new IllegalStateException("rules.yml is empty or missing");
        return RuleSet.from(root);
    }

    @Bean
    UrlChecker urlChecker(RuleSet rules) {
        return new UrlChecker(rules);
    }

    @Bean
    RuleEngine ruleEngine(RuleSet rules, UrlChecker urlChecker) {
        return new RuleEngine(rules, urlChecker);
    }

    @Bean
    RiskScorer riskScorer(RuleSet rules) {
        return new RiskScorer(rules);
    }
}
