package bot.application.repository;

import bot.domain.Card;
import java.time.Instant;
import java.util.List;

public interface CardRepository {

    List<Card> findByDeckId(long deckId);

    //выборка карточек к повторению
    List<Card> findDueCardsByDeckId(long deckId, Instant now);

    // сохранение расписания карточки
    void update(Card card);
}
