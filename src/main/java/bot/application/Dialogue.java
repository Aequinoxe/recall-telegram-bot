package bot.application;

import bot.application.repository.CardRepository;
import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.domain.Review;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.LongSupplier;

public class Dialogue {
    private final CardRepository cardRepository;
    private final ReviewRepository reviewRepository;
    private final SpacedRepetitionAlgorithm algorithm;
    private final LongSupplier reviewIdGenerator;
    private final List<Card> cards;

    private DialogueState currentState =
            DialogueState.NOT_STARTED;
    private Card currentCard;
    private int currentCardIndex = 0;

    public enum DialogueState {
        NOT_STARTED,
        WAITING_FOR_FLIP,
        WAITING_FOR_GRADE,
        FINISHED


    }

    public Dialogue(
            Deck deck,
            CardRepository cardRepository,
            ReviewRepository reviewRepository,
            SpacedRepetitionAlgorithm algorithm,
            LongSupplier reviewIdGenerator
    ) {
        this.cardRepository = cardRepository;

        this.reviewRepository = reviewRepository;

        this.reviewIdGenerator = reviewIdGenerator;

        this.algorithm = algorithm;

        this.cards = cardRepository.findDueCardsByDeckId(deck.getId(), Instant.now());
    }

    public boolean isActive() {
        return currentState == DialogueState.WAITING_FOR_FLIP || currentState == DialogueState.WAITING_FOR_GRADE;
    }

    public DialogueState getCurrentState() {
        return currentState;
    }

    public Optional<Card> getCurrentCard() {
        return Optional.ofNullable(currentCard);
    }

    public Optional<Card> start() {
        if (currentState != DialogueState.NOT_STARTED) {
            throw new IllegalStateException("Сессия уже началась");
        }

        return toNextCard();
    }

    public String flipCard() {
        if (currentState != DialogueState.WAITING_FOR_FLIP) {
            throw new IllegalStateException(
                    "Сейчас нельзя перевернуть карточку"
            );
        }

        currentState = DialogueState.WAITING_FOR_GRADE;
        return currentCard.getBack();
    }

    public Optional<Card> processGrade(Review.ReviewResult result) {
        if (currentState != DialogueState.WAITING_FOR_GRADE) {
            throw new IllegalStateException("Сначала необходимо открыть ответ");
        }
        if (result == null) {
            throw new IllegalArgumentException("Оценка не может быть null");
        }

        Instant now = Instant.now();
        // Сохраняем факт оценки
        Review review = new Review(
                reviewIdGenerator.getAsLong(),
                currentCard.getId(),
                result,
                now
        );
        reviewRepository.save(review);

        // Пересчитываем дату следующего показа
        algorithm.updateCardSchedule(currentCard, result, now);

        //Сохраняем карточку с новой датой
        cardRepository.update(currentCard);
        return toNextCard();
    }

    private Optional<Card> toNextCard() {
        if (currentCardIndex >= cards.size()) {
            currentCard = null;
            currentState = DialogueState.FINISHED;
            return Optional.empty();
        }

        currentCard = cards.get(currentCardIndex);
        currentCardIndex++;
        currentState = DialogueState.WAITING_FOR_FLIP;

        return Optional.of(currentCard);
    }
}
