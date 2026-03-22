package cz.trinera.anakon.data_importer.marc.mapper;

import lombok.extern.slf4j.Slf4j;
import org.xbib.marc.MarcField;

import java.util.List;
import java.util.Map;

@Slf4j
public class MarcElasticAutoFixer {
    
    private final String library;
    private final String base;
    private final List<FixRule> rules = List.of();

    public MarcElasticAutoFixer(String library, String base) {
        this.library = library;
        this.base = base;
    }
    
    public boolean tryFix(MarcField marcField, Map<String, List<Map<String, String>>> mappedData) {
        boolean fixed = false;
        for (FixRule rule : rules) {
            if (rule.appliesTo(marcField, library, base)) {
                fixed |= rule.apply(marcField, mappedData);
                log.debug("Rule {} applied to field '{}'", rule.getClass().getSimpleName(), marcField.getTag());
            }
        }
        return fixed;
    }

    public interface FixRule {
        boolean apply(MarcField marcField, Map<String, List<Map<String, String>>> mappedData);
        default boolean appliesTo(MarcField field, String library, String base) { return true; }
    }

}
