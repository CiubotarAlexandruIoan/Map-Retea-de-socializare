package domain;

/**
 * The status of a {@link FriendRequest}: a request starts as {@code PENDING} and is answered
 * exactly once, with {@code APPROVED} or {@code REJECTED}.
 */
public enum FriendRequestStatus {
    PENDING,
    APPROVED,
    REJECTED
}