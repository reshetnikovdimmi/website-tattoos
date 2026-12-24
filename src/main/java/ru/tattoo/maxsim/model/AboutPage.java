package ru.tattoo.maxsim.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Editable content of the public /about-me page. The page is a singleton:
 * the first row is used.
 */
@Entity
@Table(name = "about_page")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class AboutPage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "image_name")
    private String imageName;

    @Lob
    @Column(name = "heading", columnDefinition = "LONGTEXT")
    private String heading;

    @Lob
    @Column(name = "intro", columnDefinition = "LONGTEXT")
    private String intro;

    @Lob
    @Column(name = "about_title", columnDefinition = "LONGTEXT")
    private String aboutTitle;

    @Lob
    @Column(name = "about_content", columnDefinition = "LONGTEXT")
    private String aboutContent;

    @Lob
    @Column(name = "quality_title", columnDefinition = "LONGTEXT")
    private String qualityTitle;

    @Lob
    @Column(name = "quality_content", columnDefinition = "LONGTEXT")
    private String qualityContent;

    @Lob
    @Column(name = "quality_items", columnDefinition = "LONGTEXT")
    private String qualityItems;
}
