package com.joaogil.money_tracker.application.service.fakes;

import com.joaogil.money_tracker.application.port.out.persistence.UserRepository;
import com.joaogil.money_tracker.domain.exception.ConflictException;
import com.joaogil.money_tracker.domain.exception.NotFoundException;
import com.joaogil.money_tracker.domain.model.User;
import com.joaogil.money_tracker.domain.vo.Email;
import com.joaogil.money_tracker.domain.vo.UserId;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryUserRepository implements UserRepository {
    public final Map<UserId, User> store = new LinkedHashMap<>();

    @Override public boolean existsByEmail(Email email) {
        return store.values().stream().anyMatch(u -> u.email().equals(email));
    }
    @Override public User save(User user) {
        if (existsByEmail(user.email())) throw new ConflictException("email already registered");
        store.put(user.id(), user);
        return user;
    }
    @Override public Optional<User> findByEmail(Email email) {
        return store.values().stream().filter(u -> u.email().equals(email)).findFirst();
    }
    @Override public Optional<User> findById(UserId id) {
        return Optional.ofNullable(store.get(id));
    }
    @Override public User update(User user) {
        if (!store.containsKey(user.id())) throw new NotFoundException("user");
        boolean emailTakenByAnother = store.values().stream()
                .anyMatch(u -> !u.id().equals(user.id()) && u.email().equals(user.email()));
        if (emailTakenByAnother) throw new ConflictException("email already registered");   // mirrors ux_users_email
        store.put(user.id(), user);
        return user;
    }
}