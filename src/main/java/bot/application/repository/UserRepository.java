package bot.application.repository;

import java.util.UUID;
import bot.domain.User;
import java.util.Optional;
public interface UserRepository {
    void save(User user);
    Optional<User> findById(UUID id);
    void update(User user);
    boolean existsById(UUID id);
    Optional<User> findByTelegramId(Long telegramId);
}
