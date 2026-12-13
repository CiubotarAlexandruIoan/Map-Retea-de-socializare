package domain.validators;

import domain.FriendRequest;
import exceptions.ValidationException;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks that a {@link FriendRequest} has both users (different from each other), a status and a date.
 */
public class FriendRequestValidator implements Validator<FriendRequest> {
    @Override
    public void validate(FriendRequest request) {
        if (request == null) {
            throw new ValidationException("The friend request must not be null");
        }
        List<String> errors = new ArrayList<>();
        if (request.getFrom() == null || request.getTo() == null) {
            errors.add("both users must be specified");
        } else if (request.getFrom().equals(request.getTo())) {
            errors.add("a user cannot send a request to himself");
        }
        if (request.getStatus() == null) {
            errors.add("status must be specified");
        }
        if (request.getDate() == null) {
            errors.add("date must be specified");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Invalid friend request: " + String.join(", ", errors));
        }
    }
}