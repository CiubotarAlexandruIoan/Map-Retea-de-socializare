package service;

import domain.Friendship;
import domain.Tuple;
import domain.User;
import exceptions.ServiceException;
import repository.Repository;
import domain.FriendshipCriteria;
import domain.UserCriteria;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service providing operations on {@link User} entities.
 */
public class UserService {
    private final Repository<Long, User> userRepository;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepository;
    public UserService(Repository<Long, User> userRepository, Repository<Tuple<Long, Long>, Friendship> friendshipRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
    }
    private <T> Stream<T> toStream(Iterable<T> iterable) {
        return StreamSupport.stream(iterable.spliterator(), false);
    }
    /**
     * Adds a new user with an automatically generated ID.
     *
     * @param firstName the user's first name
     * @param lastName  the user's last name
     * @return the newly created user
     */
    public User addUser(String firstName, String lastName) {
        User user = new User(clean(firstName), clean(lastName));
        user.setId(nextId());
        userRepository.save(user);
        return user;
    }
    /**
     * Removes a user and all friendships involving that user.
     *
     * @param id the ID of the user to remove
     * @return the removed user
     * @throws ServiceException if no user with the given ID exists
     */
    public User removeUser(Long id) {
        User user = getUser(id);
        friendshipRepository.findAll(FriendshipCriteria.involving(id)).stream()
                .map(Friendship::getId)
                .forEach(friendshipRepository::delete);
        userRepository.delete(id);
        return user;
    }
    /**
     * Retrieves a user by ID or throws a {@link ServiceException} if not found.
     *
     * @param id the user ID
     * @return the found user
     * @throws ServiceException if no user with the given ID exists
     */
    public User getUser(Long id) {
        return userRepository.findOne(id)
                .orElseThrow(() -> new ServiceException("There is no user with id " + id));
    }
    /**
     * Returns all users.
     *
     * @return all the users, in the order they were saved
     */
    public Collection<User> getAllUsers() {
        return userRepository.findAll();
    }
    /**
     * Finds the users that satisfy a criterion (see {@link UserCriteria}); criteria are combined
     * with {@code and}, {@code or}, {@code negate}.
     *
     * @param criterion the condition a user must satisfy, must not be null
     * @return the matching users, sorted by last name, then by first name
     */
    public List<User> findUsers(Predicate<User> criterion) {
        return userRepository.findAll(criterion).stream()
                .sorted(Comparator.comparing(User::getLastName).thenComparing(User::getFirstName))
                .collect(Collectors.toList());
    }
    private Long nextId() {
        return toStream(userRepository.findAll())
                .map(User::getId)
                .reduce(0L, Long::max) + 1;
    }
    private String clean(String text) {
        return Optional.ofNullable(text)
                .map(String::trim)
                .orElse(null);
    }

}