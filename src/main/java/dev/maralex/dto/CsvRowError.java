package dev.maralex.dto;

public class CsvRowError {
    private int line;
    private String message;

    public CsvRowError() { }
    public CsvRowError(int line, String message) {
        this.line = line;
        this.message = message;
    }

    public int getLine() { return line; }
    public void setLine(int line) { this.line = line; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
