
package bot.domain;

import java.time.Instant;
import java.util.UUID;

public class Card {
    private final UUID id;
    private final UUID deckId;

    private String front;
    private String back;
    private Instant nextReviewAt;
    private int intervalDays;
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
            throw new IllegalArgumentException("Card ID cannot be null");
        }
        if (deckId == null) {
            throw new IllegalArgumentException("Deck ID cannot be null");
        }

        this.id = id;
        this.deckId = deckId;
        setFront(front);
        setBack(back);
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
            throw new IllegalArgumentException("Front text cannot be empty");
        }
        this.front = front;
    }

    public void setBack(String back) {
        if (back == null || back.isBlank()) {
            throw new IllegalArgumentException("Back text cannot be empty");
        }
        this.back = back;
    }

    public void setNextReviewAt(Instant nextReviewAt) {
        this.nextReviewAt = nextReviewAt;
    }

    public void setIntervalDays(int intervalDays) {
        if (intervalDays < 0) {
            throw new IllegalArgumentException("Interval days cannot be negative");
        }
        this.intervalDays = intervalDays;
    }

    public void setRepetitions(int repetitions) {
        if (repetitions < 0) {
            throw new IllegalArgumentException("Repetitions cannot be negative");
        }
        this.repetitions = repetitions;
    }

    public void setCardState(CardState cardState) {
        if (cardState == null) {
            throw new IllegalArgumentException("Card state cannot be null");
        }
        this.state = cardState;
    }
}
