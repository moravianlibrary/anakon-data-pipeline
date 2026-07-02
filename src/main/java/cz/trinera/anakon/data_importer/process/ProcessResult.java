package cz.trinera.anakon.data_importer.process;

public record ProcessResult(int processedRecords, int failedFields) {

    public ProcessResult(int failedFields) { this(1, failedFields); }

    public static ProcessResult empty() {
        return new ProcessResult(0, 0);
    }

    public boolean hasErrors() {
        return failedFields > 0;
    }

    public ProcessResult merge(ProcessResult other) {
        return new ProcessResult(processedRecords + other.processedRecords, failedFields + other.failedFields);
    }
}
