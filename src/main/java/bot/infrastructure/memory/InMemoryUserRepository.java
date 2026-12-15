package bot.infrastructure.memory;

import bot.application.repository.UserRepository;
import bot.domain.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class InMemoryUserRepository implements UserRepository {

    private final List<User> users = new ArrayList<>();

    @Override
    public void save(User user) {
        if (existsById(user.getId())) {
            update(user);
        } else {
            users.add(user);
        }
    }

    @Override
    public Optional<User> findById(UUID id) {
        for (User user : users) {
            if (user.getId().equals(id)) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    @Override
    public void update(User user) {
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getId().equals(user.getId())) {
                users.set(i, user);
                return;
            }
        }

        throw new IllegalArgumentException(
                "User not found: " + user.getId()
        );
    }

    @Override
    public boolean existsById(UUID id) {
        return findById(id).isPresent();
    }

    @Override
    public Optional<User> findByTelegramId(Long telegramId) {
        if (telegramId == null) {
            throw new IllegalArgumentException("Telegram ID cannot be null");
        }

        for (User user : users) {
            if (telegramId.equals(user.getTelegramId())) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }
}