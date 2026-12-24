package pk.scamshield.analysis.rules;

import java.util.Map;
import org.springframework.beans.factory.config.YamlMapFactoryBean;
import org.springframework.core.io.ClassPathResource;

/** Loads the real rules.yml, so the tests check the file that the app uses. */
final class TestRules {

    private TestRules() {
    }

    static RuleSet load() {
        YamlMapFactoryBean yaml = new YamlMapFactoryBean();
        yaml.setResources(new ClassPathResource("rules.yml"));
        Map<String, Object> root = yaml.getObject();
        return RuleSet.from(root);
    }
}
