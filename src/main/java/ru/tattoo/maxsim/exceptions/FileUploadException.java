package ru.tattoo.maxsim.exceptions;

import org.springframework.http.HttpStatus;

public class FileUploadException extends ApplicationException {

    public FileUploadException(String message) {
        super(HttpStatus.BAD_REQUEST, "FILE_UPLOAD_FAILED", message);
    }

    public FileUploadException(String message, Throwable cause) {
        super(HttpStatus.BAD_REQUEST, "FILE_UPLOAD_FAILED", message, cause);
    }

    public static FileUploadException emptyFile(String entityName) {
        return new FileUploadException("Файл не выбран для " + entityName);
    }

    public static FileUploadException invalidFormat(String fileName) {
        return new FileUploadException("Недопустимый формат файла: " + fileName
                + ". Поддерживаются: JPG, PNG, GIF, WEBP");
    }

    public static FileUploadException saveError(String fileName, Throwable cause) {
        return new FileUploadException("Ошибка при сохранении файла: " + fileName, cause);
    }
}
