package com.joaogil.money_tracker.adapter.out.persistence.user;

import com.joaogil.money_tracker.application.port.out.persistence.UserRepository;
import com.joaogil.money_tracker.domain.exception.ConflictException;
import com.joaogil.money_tracker.domain.exception.NotFoundException;
import com.joaogil.money_tracker.domain.model.User;
import com.joaogil.money_tracker.domain.vo.Email;
import com.joaogil.money_tracker.domain.vo.UserId;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Plain JPA (no Spring Data).
 * <p>
 * {@code @Repository} makes Spring translate exceptions that <em>leave</em> this bean into
 * {@code DataAccessException}s. Inside the methods we still see the raw Hibernate exceptions,
 * so {@link #save} catches {@link ConstraintViolationException} itself.
 */
@Repository
public class UserPersistenceAdapter implements UserRepository {
    private static final String UNIQUE_EMAIL_INDEX = "ux_users_email";

    @PersistenceContext
    private EntityManager em;

    @Override
    public boolean existsByEmail(Email email) {
        return em.createQuery("select count(u) > 0 from UserJpaEntity u where lower(u.email) = lower(:email)", Boolean.class)
                .setParameter("email", email.value())
                .getSingleResult();
    }

    @Override
    public User save(User user) {
        var entity = UserMapper.toEntity(user);
        try {
            em.persist(entity);
            em.flush(); // force the INSERT here so a unique-index violation surfaces now, not at commit
        } catch (ConstraintViolationException e) {
            if (UNIQUE_EMAIL_INDEX.equalsIgnoreCase(e.getConstraintName()))
                throw new ConflictException("email already registered"); // R11
            throw e; // any other integrity error → translated on the way out → 500
        }
        return UserMapper.toDomain(entity);
    }

    @Override
    public Optional<User> findByEmail(Email email) {
        TypedQuery<UserJpaEntity> query = em.createQuery("select u from UserJpaEntity u where lower(u.email) = lower(:email)", UserJpaEntity.class);
        query.setParameter("email", email.value());

        List<UserJpaEntity> users = query.getResultList();
        return users.stream().findFirst().map(UserMapper::toDomain);


    }

    @Override
    public Optional<User> findById(UserId userId) {
        UserJpaEntity userFromDB = em.find(UserJpaEntity.class, userId.value());

        return Optional.ofNullable(userFromDB).map(UserMapper::toDomain);
    }

    @Override
    public User update(User user) {
        var userEntity = em.find(UserJpaEntity.class, user.id().value());

        // Se não encontrar o User na Base de Dados, manda exception
        if(userEntity == null) {
            throw new NotFoundException("user");
        }

        // A entidade está managed: alterá-la faz com que o Hibernate gere o UPDATE (dirty checking).
        // Também garante que o toDomain() no fim devolve os valores novos.
        userEntity.updateProfile(user.name(), user.email().value());

        try {
            // Força o UPDATE a ser executado já, em vez de no commit da transação.
            // Assim, se o índice único do email for violado (ex.: outro pedido registou o mesmo email)
            // a exceção rebenta aqui dentro do try e é convertida em ConflictException (409),
            // em vez de rebentar no commit, fora deste método, e acabar num 500.
            // Nota: o flush não faz commit; só envia o SQL dentro da transação atual.
            em.flush();
        } catch(ConstraintViolationException e) {
            // Se apanhar a Race Condition de haver um e-mail já registado previamente, é aqui que é tratada
            if(UNIQUE_EMAIL_INDEX.equalsIgnoreCase(e.getConstraintName())) {
                throw new ConflictException("email already registered");
            }
            throw e;
        }

        return UserMapper.toDomain(userEntity);
    }
}
