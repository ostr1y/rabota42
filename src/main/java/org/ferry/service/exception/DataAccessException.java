package org.ferry.service.exception;

// ЗАЩИТА 2.1. RuntimeException позволяет не писать catch или throws при каждом вызове.
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        // message объясняет, что не удалось. cause сохраняет исходную ошибку и её причину.
        super(message, cause);
    }
}
