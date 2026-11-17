package repository;

import domain.Friendship;
import domain.User;
import exceptions.RepositoryException;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * Conversions between text lines and entities for the CSV files (format unchanged from lab 3).
 * The methods are meant to be used as method references by {@link FileRepository}.
 */
public final class FileFormats {
    private static final String Separator = ";";

    private FileFormats() {
    }
    /**
     * Parses a line of the form {@code id;firstName;lastName}.
     *
     * @param line the line to parse
     * @return the user described by the line
     * @throws RepositoryException if the line does not have the expected format
     */
    public static User parseUser(String line) {
        String[] parts = line.split(Separator, -1);
        if (parts.length != 3) {
            throw new RepositoryException("expected format id;firstName;lastName\"" + line + "\"");
        }
        try {
            User user = new User(parts[1].trim(), parts[2].trim());
            user.setId(Long.parseLong(parts[0].trim()));
            return user;
        } catch (NumberFormatException e) {
            throw new RepositoryException("invalid user id \"" + parts[0] + "\"", e);
        }
    }
    /**
     * Formats a user as {@code id;firstName;lastName}.
     *
     * @param user the user to format
     * @return the line for the user
     */
    public static String formatUser(User user) {
        return user.getId() + Separator + user.getFirstName() + Separator + user.getLastName();
    }
    /**
     * Parses a line of the form {@code userId1;userId2;date}.
     *
     * @param line the line to parse
     * @return the friendship described by the line
     * @throws RepositoryException if the line does not have the expected format
     */
    public static Friendship parseFriendship(String line) {
        String[] parts = line.split(Separator, -1);
        if (parts.length != 3) {
            throw new RepositoryException("expected format userId1;userId2 but found \"" + line + "\"");
        }
        try {
            return new Friendship(Long.parseLong(parts[0].trim()), Long.parseLong(parts[1].trim()), LocalDateTime.parse(parts[2].trim()));
        } catch (NumberFormatException e) {
            throw new RepositoryException("invalid user id in \"" + line + "\"", e);
        } catch (DateTimeParseException e) {
            throw new RepositoryException("invalid date \"" + parts[2] + "\" (expected e.g. 2026-10-19T10:30)", e);
        }
    }
    /**
     * Formats a friendship as {@code userId1;userId2;date}.
     *
     * @param friendship the friendship to format
     * @return the line for the friendship
     */
    public static String formatFriendship(Friendship friendship) {
        return friendship.getFirstUserId() + Separator + friendship.getSecondUserId() + Separator + friendship.getDate();
    }
}