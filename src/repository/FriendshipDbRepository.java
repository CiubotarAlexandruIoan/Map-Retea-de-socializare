package repository;

import domain.Friendship;
import domain.Tuple;
import domain.validators.Validator;

import java.util.Collection;
import java.util.Optional;

public class FriendshipDbRepository implements Repository<Tuple<Long, Long>, Friendship> {
    private final Validator<Friendship> validator;
    private final String url;
    private final String user;
    private final String password;

    public FriendshipDbRepository(Validator<Friendship> validator, String url, String user, String password) {
        this.validator = validator;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public Optional<Friendship> findOne(Tuple<Long, Long> id) {
        throw new UnsupportedOperationException("FriendshipDbRepository.findOne: implemented in lab 4");
    }

    @Override
    public Collection<Friendship> findAll() {
        throw new UnsupportedOperationException("FriendshipDbRepository.findAll: implemented in lab 4");
    }

    @Override
    public void save(Friendship entity) {
        throw new UnsupportedOperationException("FriendshipDbRepository.save: implemented in lab 4");
    }

    @Override
    public Friendship delete(Tuple<Long, Long> id) {
        throw new UnsupportedOperationException("FriendshipDbRepository.delete: implemented in lab 4");
    }
}