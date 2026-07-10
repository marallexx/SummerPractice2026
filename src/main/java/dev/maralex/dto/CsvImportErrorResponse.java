package dev.maralex.dto;

import java.time.LocalDateTime;
import java.util.List;

public class CsvImportErrorResponse {
    private final int status = 400;
    private final String message = "CSV-файл содержит ошибки. Заявки не были созданы.";
    private final LocalDateTime timestamp = LocalDateTime.now();
    private final List<CsvRowError> errors;

    public CsvImportErrorResponse(List<CsvRowError> errors) {
        this.errors = errors;
    }

    public int getStatus() { return status; }
    public String getMessage() { return message; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public List<CsvRowError> getErrors() { return errors; }
}
