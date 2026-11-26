package ru.tattoo.maxsim.exceptions;

public class BackupException extends ApplicationException {

    public BackupException(String message) {
        super(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR, "BACKUP_FAILED", message);
    }

    public BackupException(String message, Throwable cause) {
        super(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR, "BACKUP_FAILED", message, cause);
    }
}
