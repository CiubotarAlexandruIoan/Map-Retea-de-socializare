package service;

import domain.Friendship;
import domain.Tuple;
import domain.User;
import exceptions.RepositoryException;
import exceptions.ServiceException;
import repository.FriendshipPagingRepository;
import repository.Repository;
import util.paging.Page;
import util.paging.Pageable;
import util.observer.AbstractObservable;

import java.util.Collection;
import java.util.Comparator;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service providing operations on {@link Friendship} entities.
 */
public class FriendshipService extends AbstractObservable {
    private final Repository<Long, User> userRepository;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepository;
    public FriendshipService(Repository<Long, User> userRepository, Repository<Tuple<Long, Long>, Friendship> friendshipRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
    }
    private <T> Stream<T> toStream(Iterable<T> iterable) {
        return StreamSupport.stream(iterable.spliterator(), false);
    }
    /**
     * Creates a new friendship between two users.
     *
     * @param firstUserId  ID of the first user
     * @param secondUserId ID of the second user
     * @return the created friendship
     * @throws ServiceException if either user does not exist or they are already friends
     */
    public Friendship addFriendship(Long firstUserId, Long secondUserId) {
        Friendship friendship = new Friendship(firstUserId, secondUserId);
        requireUser(firstUserId);
        requireUser(secondUserId);
        friendshipRepository.findOne(friendship.getId()).ifPresent(existing -> {
            throw new ServiceException("Users " + firstUserId + " and " + secondUserId + " are already friends");
        });
        friendshipRepository.save(friendship);
        notifyObservers();
        return friendship;
    }
    /**
     * Removes the friendship between two users.
     *
     * @param firstUserId  ID of the first user
     * @param secondUserId ID of the second user
     * @return the removed friendship
     * @throws ServiceException if the users are not friends
     */
    public Friendship removeFriendship(Long firstUserId, Long secondUserId) {
        Friendship friendship = new Friendship(firstUserId, secondUserId);
        friendshipRepository.findOne(friendship.getId())
                .orElseThrow(() -> new ServiceException("Users " + firstUserId + " and " + secondUserId + " are not friends"));
        Friendship removed= friendshipRepository.delete(friendship.getId());
        notifyObservers();
        return removed;
    }
    private User requireUser(Long id) {
        return userRepository.findOne(id)
                .orElseThrow(() -> new ServiceException("There is no user with id " + id));
    }
    /**
     * Returns the set of all user IDs involved in at least one friendship,
     * using {@code flatMap}, {@code distinct}, and {@code Collectors.toSet()}.
     *
     * @return set of active user IDs
     */
    public Set<Long> getUsersInvolvedInFriendships() {
        return toStream(friendshipRepository.findAll())
                .flatMap(f -> Stream.of(f.getFirstUserId(), f.getSecondUserId()))
                .distinct()
                .collect(Collectors.toSet());
    }
    /**
     * Returns all friendships sorted by date, then by the ids of the users.
     *
     * @return sorted collection of friendships
     */
    public Collection<Friendship> getAllFriendships() {
        return toStream(friendshipRepository.findAll())
                .sorted(Comparator.comparing(Friendship::getDate)
                        .thenComparing(Friendship::getFirstUserId)
                        .thenComparing(Friendship::getSecondUserId))
                .collect(Collectors.toList());
    }

    /**
     * Returns one page of the friends of a user, ordered by id. A user without friends gives an empty
     * page with total 0.
     *
     * @param userId     the id of the user whose friends are listed
     * @param pageNumber the number of the page, counted from 0
     * @param pageSize   the maximum number of friends on the page
     * @return the page with the total number of friends; the list is empty for a page after the last one
     * @throws IllegalArgumentException if {@code pageNumber < 0} or {@code pageSize <= 0}
     * @throws ServiceException         if the user does not exist or the configured repository does not support paging
     * @throws RepositoryException      if the persistence layer fails
     */
    public Page<User> getFriendsPage(Long userId, int pageNumber, int pageSize) {
        Pageable pageable = new Pageable(pageNumber, pageSize);
        if (!(friendshipRepository instanceof FriendshipPagingRepository pagingRepository)) {
            throw new ServiceException("Paging is available only for repository.type=DATABASE");
        }
        requireUser(userId);
        return pagingRepository.findFriendsOnPage(userId, pageable);
    }
    /**
     * Tells whether two users are friends.
     *
     * @param firstUserId  ID of the first user
     * @param secondUserId ID of the second user
     * @return true if there is a friendship between them
     * @throws RepositoryException if the persistence layer fails
     */
    public boolean areFriends(Long firstUserId, Long secondUserId) {
        return friendshipRepository.findOne(new Friendship(firstUserId, secondUserId).getId()).isPresent();
    }
}