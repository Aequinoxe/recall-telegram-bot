package bot.application;

import bot.domain.Card;
import bot.domain.Review;
import java.time.Instant;

//заглушка под алгоритм повторения
public interface SpacedRepetitionAlgorithm {
    void updateCardSchedule(Card card, Review.ReviewResult grade, Instant now);
}
