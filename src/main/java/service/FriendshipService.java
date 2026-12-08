package service;

import domain.Friendship;
import domain.Tuple;
import domain.User;
import exceptions.ServiceException;
import repository.Repository;

import java.util.Collection;
import java.util.Comparator;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service providing operations on {@link Friendship} entities.
 */
public class FriendshipService {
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
        return friendshipRepository.delete(friendship.getId());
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
}