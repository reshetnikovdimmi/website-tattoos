package ru.tattoo.maxsim.controller.client;

import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.ReviewService;

@Controller
public class AboutMeController {

    @Autowired
    private ReviewService reviewService;
    @Autowired
    private ImagesQueryService imagesService;

    @GetMapping("/about-me")
    public String about(Model model) {
        List<ReviewsUser> reviews = reviewService.findLimit();
        List<ReviewsUser> ratedReviews = reviews.stream()
                .filter(review -> review.getRating() != null)
                .toList();

        model.addAttribute("reviewsLimit", reviews);
        model.addAttribute("ratedReviews", ratedReviews);
        model.addAttribute("hasRatedReviews", !ratedReviews.isEmpty());
        model.addAttribute("bestTattoos", imagesService.findByFlagTrue());
        return "about-me";
    }

}
