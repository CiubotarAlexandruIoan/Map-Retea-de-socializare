package repository;

import domain.User;
import domain.validators.Validator;

import java.util.Collection;
import java.util.Optional;

public class UserDbRepository implements Repository<Long, User> {
    private final Validator<User> validator;
    private final String url;
    private final String user;
    private final String password;

    public UserDbRepository(Validator<User> validator, String url, String user, String password) {
        this.validator = validator;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public Optional<User> findOne(Long id) {
        throw new UnsupportedOperationException("UserDbRepository.findOne: implemented in lab 4");
    }

    @Override
    public Collection<User> findAll() {
        throw new UnsupportedOperationException("UserDbRepository.findAll: implemented in lab 4");
    }

    @Override
    public void save(User entity) {
        throw new UnsupportedOperationException("UserDbRepository.save: implemented in lab 4");
    }

    @Override
    public User delete(Long id) {
        throw new UnsupportedOperationException("UserDbRepository.delete: implemented in lab 4");
    }
}