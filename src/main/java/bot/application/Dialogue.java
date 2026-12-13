package bot.application;

import bot.application.repository.CardRepository;
import bot.application.repository.ReviewRepository;
import bot.domain.Card;
import bot.domain.Deck;
import bot.domain.Review;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

public class Dialogue {

    //saving the results of the repetition
    private final ReviewRepository reviewRepository;
    private final CardRepository cardRepository;

    //generation of Review record IDs
    private final Supplier<UUID> reviewIdGenerator;

    //list of cards
    private List<Card> cards;

    private final UUID deckId;
    private final SpacedRepetitionService spacedRepetitionService;

    private DialogueState currentState =
            DialogueState.NOT_STARTED;

    //the card that the user is currently studying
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
            Supplier<UUID> reviewIdGenerator
    ) {
        this.reviewRepository = reviewRepository;
        this.cardRepository = cardRepository;
        this.reviewIdGenerator = reviewIdGenerator;
        this.deckId = deck.getId();
        this.spacedRepetitionService = new SpacedRepetitionService();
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

    //It is being verified that the training session has not yet begun
    //Optional<Card> - because the deck might be empty
    public Optional<Card> start() {
        if (currentState != DialogueState.NOT_STARTED) {
            throw new IllegalStateException("Сессия уже началась");
        }

        cards = cardRepository.findDueByDeckId(deckId, Instant.now());

        return toNextCard();
    }

    //It is verified that the card is allowed to be turned over.
    public String flipCard() {
        if (currentState != DialogueState.WAITING_FOR_FLIP) {
            throw new IllegalStateException("Сейчас нельзя перевернуть карточку");
        }

        currentState = DialogueState.WAITING_FOR_GRADE;
        return currentCard.getBack();
    }

    //It is verified that the answer is already open.
    public Optional<Card> processGrade(Review.ReviewResult result) {
        if (currentState != DialogueState.WAITING_FOR_GRADE) {
            throw new IllegalStateException("Сначала необходимо открыть ответ");
        }

        if (result == null) {
            throw new IllegalArgumentException("Оценка не может быть null");
        }

        Instant reviewedAt = Instant.now();

        Review review = new Review(
                reviewIdGenerator.get(),
                currentCard.getId(),
                result,
                reviewedAt
        );

        spacedRepetitionService.processReview(
                currentCard,
                result,
                reviewedAt
        );

        cardRepository.update(currentCard);

        reviewRepository.save(review);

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