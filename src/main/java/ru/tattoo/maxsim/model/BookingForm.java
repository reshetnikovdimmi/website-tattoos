package ru.tattoo.maxsim.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class BookingForm {
    @NotNull(message = "Выберите услугу")
    private Long serviceItemId;

    @NotNull(message = "Выберите дату")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    @NotNull(message = "Выберите время")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotBlank(message = "Укажите имя")
    @Size(max = 255, message = "Имя слишком длинное")
    private String clientName;

    @NotBlank(message = "Укажите телефон")
    @Size(max = 50, message = "Телефон слишком длинный")
    private String clientPhone;

    @NotBlank(message = "Укажите email")
    @Email(message = "Некорректный email")
    @Size(max = 255, message = "Email слишком длинный")
    private String clientEmail;

    @Size(max = 4000, message = "Комментарий слишком длинный")
    private String comment;
}
