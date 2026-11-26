package ru.tattoo.maxsim.exceptions;

public class YandexDiskException extends ApplicationException {
    public YandexDiskException(String message) {
        super(org.springframework.http.HttpStatus.BAD_GATEWAY, "YANDEX_DISK_FAILED", message);
    }
    public YandexDiskException(String message, Throwable cause) {
        super(org.springframework.http.HttpStatus.BAD_GATEWAY, "YANDEX_DISK_FAILED", message, cause);
    }
}
