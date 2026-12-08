package repository;

import domain.Entity;
import domain.validators.Validator;
import exceptions.RepositoryException;
import exceptions.ValidationException;

import java.util.*;
import java.util.function.Function;

/**
 * Repository that keeps the entities in memory.
 *
 * @param <ID> the type of the entity identifier
 * @param <E>  the type of the stored entities
 */
public class InMemoryRepository <ID,E extends Entity<ID>> implements Repository<ID,E> {
    protected final Map<ID,E> entities=new LinkedHashMap<>();
    private final Validator<E> validator;
    private final Function<Set<ID>, ID> idGenerator;

    /**
     * Creates a repository that requires every saved entity to already have an id.
     *
     * @param validator the entity validator
     */
    public InMemoryRepository(Validator<E> validator) {
        this(validator, null);
    }

    /**
     * Creates a repository that generates the id of the entities saved without one.
     *
     * @param validator   the entity validator
     * @param idGenerator computes a new id from the set of the existing ids; null if ids are required
     */
    public InMemoryRepository(Validator<E> validator, Function<Set<ID>, ID> idGenerator) {
        this.validator = validator;
        this.idGenerator = idGenerator;
    }
    @Override
    public Optional<E> findOne(ID id) {
        if(id==null){
            throw new IllegalArgumentException("The id must not be null");
        }
        return Optional.ofNullable(entities.get(id));
    }
    @Override
    public Collection<E> findAll() {
        return new ArrayList<>(entities.values());
    }
    /**
     * {@inheritDoc}
     *
     * @param entity the entity to save (must not be null); if its id is null the id generator gives it one
     * @throws IllegalArgumentException if the entity is null, or its id is null and there is no id generator
     * @throws ValidationException      if the entity is not valid
     * @throws RepositoryException      if an entity with the same id already exists
     */
    @Override
    public void save(E entity) {
        if(entity==null){
            throw new IllegalArgumentException("The entity must not be null");
        }
        validator.validate(entity);
        if(entity.getId()==null){
            if(idGenerator==null){
                throw new IllegalArgumentException("The id must not be null");
            }
            entity.setId(idGenerator.apply(entities.keySet()));
        }
        if(entities.containsKey(entity.getId())){
            throw new RepositoryException("The entity with that id"+entity.getId()+" already exists");
        }
        entities.put(entity.getId(),entity);
    }
    @Override
    public E delete(ID id) {
        if(id==null){
            throw new IllegalArgumentException("The id must not be null");
        }
        E removed = entities.remove(id);
        if(removed==null){
            throw new RepositoryException("The is no entity with id "+id);
        }
        return removed;
    }
    /**
     * {@inheritDoc}
     *
     * @param entity the new state of the entity (must not be null and must have an id)
     * @return empty if the entity was updated, the given entity if its id does not exist
     * @throws IllegalArgumentException if the entity or its id is null
     * @throws ValidationException      if the entity is not valid
     */
    @Override
    public Optional<E> update(E entity) {
        if(entity==null||entity.getId()==null){
            throw new IllegalArgumentException("The entity and its id must not be null");
        }
        validator.validate(entity);
        return entities.replace(entity.getId(), entity) == null ? Optional.of(entity) : Optional.empty();
    }
}