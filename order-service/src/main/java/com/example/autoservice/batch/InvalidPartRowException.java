package com.example.autoservice.batch;

// Некоректний рядок (порушено правило). Skippable: крок пропускає рядок і логує номер та причину.
public class InvalidPartRowException extends RuntimeException {

    private final int lineNumber;

    public InvalidPartRowException(int lineNumber, String reason) {
        super(reason);
        this.lineNumber = lineNumber;
    }

    public int getLineNumber() {
        return lineNumber;
    }
}
