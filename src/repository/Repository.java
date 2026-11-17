package repository;

import domain.Entity;
import exceptions.RepositoryException;
import exceptions.ValidationException;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Generic CRUD repository interface.
 *
 * @param <ID> the type of the entity identifier
 * @param <E>  the type of entities stored in the repository
 */
public interface Repository<ID, E extends Entity<ID>> {
    /**
     * Finds the entity with the specified id.
     *
     * @param id the id of the entity to be returned (must not be null)
     * @return an {@link Optional} encapsulating the entity with the given id, or empty if not found
     * @throws IllegalArgumentException if the given id is null
     */
    Optional<E> findOne(ID id);
    /**
     * Returns all entities in the repository.
     *
     * @return a collection of all entities
     */
    Collection<E> findAll();
    /**
     * Returns all entities in the repository that match the given predicate filter.
     *
     * @param filter the predicate used to filter entities (must not be null)
     * @return a list of entities satisfying {@code filter}
     * @throws IllegalArgumentException if {@code filter} is null
     */
    default List<E> findAll(Predicate<E> filter) {
        if (filter == null) {
            throw new IllegalArgumentException("The filter predicate must not be null");
        }
        return StreamSupport.stream(findAll().spliterator(), false)
                .filter(filter)
                .collect(Collectors.toList());
    }
    /**
     * Saves the given entity in the repository.
     *
     * @param entity the entity to save (must not be null)
     * @throws IllegalArgumentException if the entity or its id is null
     * @throws ValidationException      if the entity is not valid
     * @throws RepositoryException      if an entity with the same id already exists or persistence fails
     */
    void save(E entity);
    /**
     * Deletes the entity with the specified id.
     *
     * @param id the id of the entity to delete (must not be null)
     * @return the removed entity
     * @throws IllegalArgumentException if the id is null
     * @throws RepositoryException      if no entity with the given id exists or persistence fails
     */
    E delete(ID id);
}