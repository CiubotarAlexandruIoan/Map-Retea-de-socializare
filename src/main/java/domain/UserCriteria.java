package domain;

import java.util.function.Predicate;

/**
 * Utility class providing static search criteria ({@link Predicate}) for {@link User} entities.
 */
public final class UserCriteria {

    private UserCriteria() {
    }

    /**
     * Checks whether a user has a short last name (at most 4 characters).
     * Used as a method reference: {@code UserCriteria::hasShortLastName}.
     *
     * @param user the user to test
     * @return true if the user's last name has at most 4 characters
     */
    public static boolean hasShortLastName(User user) {
        return user != null && user.getLastName() != null && user.getLastName().length() <= 4;
    }

    /**
     * Returns a predicate that matches users whose first name starts with the given prefix (case-insensitive).
     *
     * @param prefix the prefix to match
     * @return a predicate matching users by first name prefix
     */
    public static Predicate<User> firstNameStartingWith(String prefix) {
        return user -> user.getFirstName() != null
                && user.getFirstName().toLowerCase().startsWith(prefix.toLowerCase());
    }

    /**
     * Returns a predicate that matches users whose last name starts with the given prefix (case-insensitive).
     *
     * @param prefix the prefix to match
     * @return a predicate matching users by last name prefix
     */
    public static Predicate<User> lastNameStartingWith(String prefix) {
        return user -> user.getLastName() != null
                && user.getLastName().toLowerCase().startsWith(prefix.toLowerCase());
    }
}