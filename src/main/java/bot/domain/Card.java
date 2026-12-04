package bot.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public class Card {
    private final UUID id;
    private final UUID deckId;

    private String front;
    private String back;

    // Time of the next scheduled review. Used for all modes.
    private Instant nextReviewAt;

    // Current long-term interval, measured in days.
    private int intervalDays = 0;

    // Number of successful repetitions since the last failure.
    private int repetitions = 0;

    // Multiplier used to calculate future review intervals.
    private double easeFactor = 2.5;

    // Current position in the short learning steps.
    private LearningStep learningStep = LearningStep.FIRST;

    public enum LearningStep {
        FIRST(Duration.ofMinutes(5)),  // Also used as a default step
        SECOND(Duration.ofMinutes(10));

        private final Duration duration;

        LearningStep(Duration duration) {
            this.duration = duration;
        }

        public Duration getDuration() {
            return duration;
        }
    }

    public enum CardState {
        NEW,
        LEARNING,
        REVIEW,
        RELEARNING  // используется лишь в качестве маркера состояния (currently). Логика обработки повторяет LEARNING.
    }

    private CardState state = CardState.NEW;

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

    public double getEaseFactor() {
        return easeFactor;
    }

    public LearningStep getLearningStep() {
        return learningStep;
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

    public void setEaseFactor(double easeFactor) {
        if (!Double.isFinite(easeFactor) || easeFactor < 1.3) {
            throw new IllegalArgumentException(
                    "Ease factor cannot be less than 1.3"
            );
        }

        this.easeFactor = easeFactor;
    }

    public void setLearningStep(LearningStep learningStep) {
        if (learningStep == null) {
            throw new IllegalArgumentException(
                    "Learning step cannot be null"
            );
        }

        this.learningStep = learningStep;
    }

    public void setCardState(CardState cardState) {
        if (cardState == null) {
            throw new IllegalArgumentException("Card state cannot be null");
        }
        this.state = cardState;
    }
}