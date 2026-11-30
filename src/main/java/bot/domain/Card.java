package bot.domain;

import java.time.Instant;
import java.util.UUID;

public class Card {
    private final UUID id;
    private final UUID deckId;

    private String front;
    private String back;

    // The time when the card is scheduled for its next review.
    private Instant nextReviewAt;

    // The current interval between card reviews.
    private int intervalDays;

    // The number of times the card has been reviewed.
    private int repetitions;

    public enum CardState {
        NEW,
        LEARNING,
        REVIEW,
        RELEARNING
    }

    private CardState state;

    public Card(UUID id, UUID deckId, String front, String back) {
        if (id == null) {
            throw new IllegalArgumentException("ID карточки не может быть null");
        }
        if (deckId == null) {
            throw new IllegalArgumentException("ID колоды не может быть null");
        }
        //card cannot be empty
        if (front == null || front.isBlank()) {
            throw new IllegalArgumentException("Лицевая сторона карточки не может быть пустой");
        }
        if (back == null || back.isBlank()) {
            throw new IllegalArgumentException("Обратная сторона карточки не может быть пустой");
        }

        this.id = id;
        this.deckId = deckId;
        this.front = front;
        this.back = back;
        this.state = CardState.NEW;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDeckId() {
        return deckId;
    }

    public String getFront() {
        return front;
    }

    public String getBack() {
        return back;
    }

    public Instant getNextReviewAt() {
        return nextReviewAt;
    }

    public int getIntervalDays() {
        return intervalDays;
    }

    public int getRepetitions() {
        return repetitions;
    }

    public CardState getCardState() {
        return state;
    }

    public void setFront(String front) {
        if (front == null || front.isBlank()) {
            throw new IllegalArgumentException("Лицевая сторона карточки не может быть пустой");
        }
        this.front = front;
    }

    public void setBack(String back) {
        if (back == null || back.isBlank()) {
            throw new IllegalArgumentException("Обратная сторона карточки не может быть пустой");
        }
        this.back = back;
    }

    public void setNextReviewAt(Instant nextReviewAt) {
        this.nextReviewAt = nextReviewAt;
    }

    public void setIntervalDays(int intervalDays) {
        this.intervalDays = intervalDays;
    }

    public void setRepetitions(int repetitions) {
        this.repetitions = repetitions;
    }

    public void setCardState(CardState cardState) {
        this.state = cardState;
    }
}
