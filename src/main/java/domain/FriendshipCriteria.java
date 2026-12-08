package domain;
import java.util.function.Predicate;
/**
 * Search criteria for friendships, usable with {@link repository.Repository#findAll(Predicate)}.
 */
public final class FriendshipCriteria {
    private FriendshipCriteria(){}
    /**
     * Matches the friendships in which the given user is one of the two friends.
     *
     * @param userId the id of the user
     * @return a predicate over friendships
     */
    public static Predicate<Friendship> involving(Long userId){
        return friendship->friendship.involves(userId);
    }
}
