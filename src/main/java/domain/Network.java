package domain;

import exceptions.ServiceException;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Graph representation of the social network built from users and friendships.
 */
public class Network {
    private final Map<Long, Set<Long>> adjacency;
    /**
     * Constructs the network graph using Stream API.
     *
     * @param users       all users in the network
     * @param friendships all friendships in the network
     * @throws ServiceException if a friendship refers to a non-existent user
     */
    public Network(Collection<User> users, Collection<Friendship> friendships) {
        Set<Long> userIds = users.stream()
                .map(User::getId)
                .collect(Collectors.toSet());
        friendships.stream()
                .filter(friendship -> !userIds.contains(friendship.getFirstUserId())
                        || !userIds.contains(friendship.getSecondUserId()))
                .findFirst()
                .ifPresent(friendship -> {
                    throw new ServiceException("Inconsistent data: friendship " + friendship.getFirstUserId() + "-"
                            + friendship.getSecondUserId() + " refers to a user that does not exist");
                });

        Map<Long, Set<Long>> neighbours = friendships.stream()
                .flatMap(friendship -> Stream.of(
                        new Tuple<>(friendship.getFirstUserId(), friendship.getSecondUserId()),
                        new Tuple<>(friendship.getSecondUserId(), friendship.getFirstUserId())))
                .collect(Collectors.groupingBy(Tuple::getLeft,
                        Collectors.mapping(Tuple::getRight, Collectors.toSet())));
        this.adjacency = userIds.stream()
                .collect(Collectors.toMap(id -> id,
                        id -> new TreeSet<>(neighbours.getOrDefault(id, Collections.emptySet())),
                        (first, second) -> first, TreeMap::new));
    }

    /**
     * Computes the connected components of the network. The functions given to the stream do not
     * change anything outside it: each component is computed independently and the duplicates
     * (the same component reached from each of its members) are removed with {@code distinct}.
     *
     * @return list of connected components (each component is a sorted list of user IDs),
     *         ordered by their smallest id
     */
    public List<List<Long>> connectedComponents() {
        return adjacency.keySet().stream()
                .map(this::componentOf)
                .distinct()
                .<List<Long>>map(ArrayList::new)
                .collect(Collectors.toList());
    }

    /**
     * Returns the number of connected components (communities) using {@code count()}.
     *
     * @return number of communities
     */
    public int numberOfCommunities() {
        return (int) connectedComponents().stream().count();
    }
    /**
     * Finds the most sociable communities (connected components with the maximum longest simple path).
     * Uses {@code groupingBy} and {@code max(Comparator.comparingInt(...))}.
     *
     * @return list of communities tied for the longest path, or empty list if network has no users
     */
    public List<Community> mostSociableCommunities() {
        List<Community> allCommunities = connectedComponents().stream()
                .map(members -> new Community(members, longestPath(members)))
                .collect(Collectors.toList());

        Optional<Integer> maxPathLength = allCommunities.stream()
                .max(Comparator.comparingInt(Community::getLongestPath))
                .map(Community::getLongestPath);

        return maxPathLength
                .map(maxLen -> allCommunities.stream()
                        .filter(c -> c.getLongestPath() == maxLen)
                        .collect(Collectors.toList()))
                .orElseGet(ArrayList::new);
    }
    /** All the users reachable from {@code start}, found level by level (breadth-first). */
    private Set<Long> componentOf(Long start) {
        return expand(new TreeSet<>(Collections.singleton(start)), Collections.singleton(start));
    }
    private Set<Long> expand(Set<Long> component, Set<Long> frontier) {
        Set<Long> next = frontier.stream()
                .flatMap(node -> adjacency.get(node).stream())
                .filter(neighbour -> !component.contains(neighbour))
                .collect(Collectors.toCollection(TreeSet::new));
        if (next.isEmpty()) {
            return component;
        }
        Set<Long> grown = new TreeSet<>(component);
        grown.addAll(next);
        return expand(grown, next);
    }
    private int longestPath(List<Long> members) {
        int best = 0;
        int maximumPossible = members.size() - 1;
        for (Long start : members) {
            Set<Long> onPath = new HashSet<>();
            onPath.add(start);
            best = Math.max(best, extendPath(start, onPath, 0));
            if (best == maximumPossible) {
                break;
            }
        }
        return best;
    }
    private int extendPath(Long node, Set<Long> onPath, int length) {
        int best = length;
        for (Long neighbour : adjacency.get(node)) {
            if (onPath.add(neighbour)) {
                best = Math.max(best, extendPath(neighbour, onPath, length + 1));
                onPath.remove(neighbour);
            }
        }
        return best;
    }
}