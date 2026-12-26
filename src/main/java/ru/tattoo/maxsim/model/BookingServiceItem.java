package ru.tattoo.maxsim.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "booking_service_item")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class BookingServiceItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false)
    private String title;

    @Lob
    @Column(name = "description", columnDefinition = "LONGTEXT")
    private String description;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "price_from")
    private Integer priceFrom;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;
}
