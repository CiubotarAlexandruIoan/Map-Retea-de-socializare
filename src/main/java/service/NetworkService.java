package service;

import domain.Community;
import domain.Friendship;
import domain.Network;
import domain.Tuple;
import domain.User;
import repository.Repository;

import java.util.List;

/**
 * Service for computing community structure and sociability metrics of the network.
 */
public class NetworkService {
    private final Repository<Long, User> userRepository;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepository;
    public NetworkService(Repository<Long, User> userRepository, Repository<Tuple<Long, Long>, Friendship> friendshipRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
    }
    /**
     * Computes the number of connected components (communities) in the network.
     *
     * @return number of communities
     */
    public int numberOfCommunities() {
        return buildNetwork().numberOfCommunities();
    }
    /**
     * Computes the most sociable communities (connected components with the longest simple path).
     *
     * @return list of most sociable communities
     */
    public List<Community> mostSociableCommunities() {
        return buildNetwork().mostSociableCommunities();
    }
    private Network buildNetwork() {
        return new Network(userRepository.findAll(), friendshipRepository.findAll());
    }
}