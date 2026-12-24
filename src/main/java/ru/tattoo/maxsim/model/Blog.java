package ru.tattoo.maxsim.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.util.Date;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Entity
@ToString
public class Blog{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "image_name")
    private String imageName;
    @Lob
    @Column(name = "description", columnDefinition = "LONGTEXT")
    private String description;
    @Column(name = "section")
    private String section;
    @Lob
    @Column(name = "title", columnDefinition = "LONGTEXT")
    private String title;
    @Lob
    @Column(name = "subtitle", columnDefinition = "LONGTEXT")
    private String subtitle;
    @Lob
    @Column(name = "content", columnDefinition = "LONGTEXT")
    private String content;

    @Temporal(TemporalType.DATE)
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(name = "date")
    private Date date;
}
