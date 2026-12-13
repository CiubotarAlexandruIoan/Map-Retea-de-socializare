package service;

import domain.Friendship;
import domain.Tuple;
import domain.User;
import exceptions.RepositoryException;
import exceptions.ServiceException;
import exceptions.ValidationException;
import repository.PagingRepository;
import repository.Repository;
import util.paging.Page;
import util.paging.Pageable;
import domain.FriendshipCriteria;
import domain.UserCriteria;
import util.observer.AbstractObservable;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Service providing operations on {@link User} entities.
 */
public class UserService extends AbstractObservable {
    private final Repository<Long, User> userRepository;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepository;
    public UserService(Repository<Long, User> userRepository, Repository<Tuple<Long, Long>, Friendship> friendshipRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
    }
    /**
     * Adds a new user. The id is not chosen here: the repository (the database, for DATABASE) generates
     * it and sets it on the returned user.
     *
     * @param firstName the user's first name
     * @param lastName  the user's last name
     * @return the newly created user, with the generated id
     * @throws ValidationException if the name is not valid
     * @throws RepositoryException if the persistence layer fails
     */
    public User addUser(String firstName, String lastName) {
        User user = new User(clean(firstName), clean(lastName));
        userRepository.save(user);
        notifyObservers();
        return user;
    }
    /**
     * Changes the name of an existing user; the id stays the same.
     *
     * @param id        the id of the user to change
     * @param firstName the new first name
     * @param lastName  the new last name
     * @return the user with the new data
     * @throws ServiceException    if no user with the given id exists
     * @throws ValidationException if the new data is not valid
     * @throws RepositoryException if the persistence layer fails
     */
    public User updateUser(Long id, String firstName, String lastName) {
        User updated = new User(clean(firstName), clean(lastName));
        updated.setId(id);
        userRepository.update(updated).ifPresent(missing -> {
            throw new ServiceException("There is no user with id " + id);
        });
        notifyObservers();
        return updated;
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
        notifyObservers();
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

    /**
     * Tells whether the users can be listed page by page (only for the DATABASE repository).
     *
     * @return true if {@link #getUsersPage(int, int)} can be used
     */
    public boolean isPagingSupported() {
        return userRepository instanceof PagingRepository;
    }

    /**
     * Returns one page of users, ordered by id.
     *
     * @param pageNumber the number of the page, counted from 0
     * @param pageSize   the maximum number of users on the page
     * @return the page with the total number of users; the list is empty for a page after the last one
     * @throws IllegalArgumentException if {@code pageNumber < 0} or {@code pageSize <= 0}
     * @throws ServiceException         if the configured repository does not support paging
     * @throws RepositoryException      if the persistence layer fails
     */
    public Page<User> getUsersPage(int pageNumber, int pageSize) {
        Pageable pageable = new Pageable(pageNumber, pageSize);
        if (!(userRepository instanceof PagingRepository<Long, User> pagingRepository)) {
            throw new ServiceException("Paging is available only for repository.type=DATABASE");
        }
        return pagingRepository.findAllOnPage(pageable);
    }
    private String clean(String text) {
        return Optional.ofNullable(text)
                .map(String::trim)
                .orElse(null);
    }

}