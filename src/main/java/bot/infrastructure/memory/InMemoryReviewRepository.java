package bot.infrastructure.memory;

import bot.application.repository.ReviewRepository;
import bot.domain.Review;

import java.util.ArrayList;
import java.util.List;

public class InMemoryReviewRepository implements ReviewRepository {

    private final List<Review> reviews;

    public InMemoryReviewRepository() {
        this.reviews = new ArrayList<>();
    }

    @Override
    public void save(Review review) {
        for (Review existingReview : reviews) {
            if (existingReview.getId().equals(review.getId())) {
                return;
            }
        }

        reviews.add(review);
    }
}