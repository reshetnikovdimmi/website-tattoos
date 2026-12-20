package ru.tattoo.maxsim.controller.client;

import org.springframework.beans.factory.annotation.Autowired;
import ru.tattoo.maxsim.model.AboutPage;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.service.interf.AboutPageService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.ReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

@Controller
public class AboutMeController {

    @Autowired
    private ReviewService reviewService;
    @Autowired
    private ImagesQueryService imagesService;
    @Autowired
    private AboutPageService aboutPageService;

    @GetMapping("/about-me")
    public String about(Model model) {
        List<ReviewsUser> reviews = reviewService.findLimit();
        List<ReviewsUser> ratedReviews = reviews.stream()
                .filter(review -> review.getRating() != null)
                .toList();

        AboutPage page = aboutPageService.getPage().orElse(null);
        model.addAttribute("aboutPage", page);
        model.addAttribute("aboutPageHasContent", hasContent(page));
        model.addAttribute("aboutParagraphs", page == null ? List.of() : splitParagraphs(page.getAboutContent()));
        model.addAttribute("aboutQualityItems", page == null ? List.of() : splitLines(page.getQualityItems()));
        model.addAttribute("reviewsLimit", reviews);
        model.addAttribute("ratedReviews", ratedReviews);
        model.addAttribute("hasRatedReviews", !ratedReviews.isEmpty());
        model.addAttribute("bestTattoos", imagesService.findByFlagTrue());
        return "about-me";
    }

    private boolean hasContent(AboutPage page) {
        return page != null && Stream.of(
                        page.getHeading(), page.getIntro(), page.getAboutTitle(), page.getAboutContent(),
                        page.getQualityTitle(), page.getQualityContent(), page.getQualityItems())
                .anyMatch(value -> value != null && !value.isBlank());
    }

    private List<String> splitParagraphs(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split("\\R\\s*\\R"))
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .toList();
    }

    private List<String> splitLines(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split("\\R"))
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .toList();
    }
}
