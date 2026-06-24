package cz.trinera.anakon.data_importer.process.record.validate;

@FunctionalInterface
public interface ValidationRule<T> {
    void validate(T value, Issues issues);
}
