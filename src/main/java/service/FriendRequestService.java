package service;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import exceptions.RepositoryException;
import exceptions.ServiceException;
import exceptions.ValidationException;
import repository.Repository;
import util.observer.AbstractObservable;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for friend requests. A request is sent, stays {@link FriendRequestStatus#PENDING} and is answered once by
 * its recipient; the friendship is saved only when the request is approved. It is
 * {@link util.observer.Observable}: the observers (the controllers) are notified after every successful
 * send, approve or reject.
 */
public class FriendRequestService extends AbstractObservable {
    private final Repository<Long, FriendRequest> requestRepository;
    private final UserService userService;
    private final FriendshipService friendshipService;

    /**
     * Creates the service.
     *
     * @param requestRepository the storage of the requests
     * @param userService       used to check that the users exist
     * @param friendshipService used to check and to save the friendships
     */
    public FriendRequestService(Repository<Long, FriendRequest> requestRepository,
                                UserService userService, FriendshipService friendshipService) {
        this.requestRepository = requestRepository;
        this.userService = userService;
        this.friendshipService = friendshipService;
    }

    /**
     * Sends a friend request (status PENDING).
     *
     * @param fromId the id of the user who sends the request
     * @param toId   the id of the user who receives it
     * @return the saved request, with the generated id
     * @throws IllegalArgumentException if one of the ids is null
     * @throws ServiceException         if a user does not exist, the users are the same, they are already
     *                                  friends, or there is already a PENDING request between them (in any direction)
     * @throws ValidationException      if the request is not valid
     * @throws RepositoryException      if the persistence layer fails
     */
    public FriendRequest sendRequest(Long fromId, Long toId) {
        userService.getUser(fromId);
        userService.getUser(toId);
        if (fromId.equals(toId)) {
            throw new ServiceException("A user cannot send a friend request to himself");
        }
        if (friendshipService.areFriends(fromId, toId)) {
            throw new ServiceException("Users " + fromId + " and " + toId + " are already friends");
        }
        boolean alreadyPending = !requestRepository
                .findAll(request -> request.getStatus() == FriendRequestStatus.PENDING && request.isBetween(fromId, toId))
                .isEmpty();
        if (alreadyPending) {
            throw new ServiceException("There is already a pending friend request between users " + fromId + " and " + toId);
        }
        FriendRequest request = new FriendRequest(fromId, toId);
        requestRepository.save(request);
        notifyObservers();
        return request;
    }

    /**
     * Approves a request: the friendship between the two users is saved and the status becomes APPROVED.
     *
     * @param requestId the id of the request
     * @param userId    the id of the user who answers (must be the recipient)
     * @return the updated request
     * @throws ServiceException    if the request does not exist, {@code userId} is not the recipient, or the
     *                             request was already answered
     * @throws RepositoryException if the persistence layer fails
     */
    public FriendRequest approve(Long requestId, Long userId) {
        return answer(requestId, userId, FriendRequestStatus.APPROVED);
    }

    /**
     * Rejects a request: the status becomes REJECTED and no friendship is saved.
     *
     * @param requestId the id of the request
     * @param userId    the id of the user who answers (must be the recipient)
     * @return the updated request
     * @throws ServiceException    if the request does not exist, {@code userId} is not the recipient, or the
     *                             request was already answered
     * @throws RepositoryException if the persistence layer fails
     */
    public FriendRequest reject(Long requestId, Long userId) {
        return answer(requestId, userId, FriendRequestStatus.REJECTED);
    }

    /**
     * Returns the requests received by a user, with any status, the newest first.
     *
     * @param userId the id of the recipient
     * @return the received requests
     * @throws RepositoryException if the persistence layer fails
     */
    public List<FriendRequest> getReceivedRequests(Long userId) {
        return requestRepository.findAll(request -> request.getTo().equals(userId)).stream()
                .sorted(Comparator.comparing(FriendRequest::getDate).reversed()
                        .thenComparing(Comparator.comparing(FriendRequest::getId).reversed()))
                .collect(Collectors.toList());
    }

    private FriendRequest answer(Long requestId, Long userId, FriendRequestStatus newStatus) {
        FriendRequest request = requestRepository.findOne(requestId)
                .orElseThrow(() -> new ServiceException("There is no friend request with id " + requestId));
        if (!request.getTo().equals(userId)) {
            throw new ServiceException("Only the recipient (user " + request.getTo() + ") can answer this request");
        }
        if (request.getStatus() != FriendRequestStatus.PENDING) {
            throw new ServiceException("The request was already answered (" + request.getStatus() + ")");
        }
        if (newStatus == FriendRequestStatus.APPROVED) {
            friendshipService.addFriendship(request.getFrom(), request.getTo());
        }
        request.setStatus(newStatus);
        requestRepository.update(request).ifPresent(missing -> {
            throw new ServiceException("There is no friend request with id " + requestId);
        });
        notifyObservers();
        return request;
    }
}