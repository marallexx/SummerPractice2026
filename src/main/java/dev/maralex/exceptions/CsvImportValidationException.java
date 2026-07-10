package dev.maralex.exceptions;

import dev.maralex.dto.CsvRowError;

import java.util.List;

public class CsvImportValidationException extends RuntimeException {
    private final List<CsvRowError> errors;

    public CsvImportValidationException(List<CsvRowError> errors) {
        super("CSV-файл содержит ошибки");
        this.errors = errors;
    }

    public List<CsvRowError> getErrors() { return errors; }
}
