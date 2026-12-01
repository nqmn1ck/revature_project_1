package service;

import java.util.List;


public record OperationResult<T>(T value, List<String> warnings) {
    public OperationResult {
        warnings = List.copyOf(warnings);
    }
    public boolean hasWarnings() { return !warnings.isEmpty(); }
}
