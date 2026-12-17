package ru.tattoo.maxsim.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Table(name = "seo_settings")
@Getter
@Setter
@NoArgsConstructor
public class SeoSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sitemap_enabled", nullable = false)
    private boolean sitemapEnabled = true;

    @Lob
    @Column(name = "sitemap_paths")
    private String sitemapPaths;

    @Lob
    @Column(name = "robots_txt")
    private String robotsTxt;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;
}
