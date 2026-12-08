package repository;

import domain.Friendship;
import domain.Tuple;
import domain.User;
import util.paging.Page;
import util.paging.Pageable;

public interface FriendshipPagingRepository extends Repository<Tuple<Long, Long>, Friendship> {
    /**
     * Returns one page of the friends of a user, ordered by the friend's id, with the total number
     * of friends. A user without friends gives an empty page with total 0.
     *
     * @throws IllegalArgumentException if {@code userId} or {@code pageable} is null
     */
    Page<User> findFriendsOnPage(Long userId, Pageable pageable);
}