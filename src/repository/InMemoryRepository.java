package repository;

import domain.Entity;
import domain.validators.Validator;
import exceptions.RepositoryException;

import java.util.*;

public class InMemoryRepository <ID,E extends Entity<ID>> implements Repository<ID,E> {
    protected final Map<ID,E> entities=new LinkedHashMap<>();
    private final Validator<E> validator;
    public InMemoryRepository(Validator<E> validator) {
        this.validator = validator;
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
    @Override
    public void save(E entity) {
        if(entity==null|| entity.getId()==null){
            throw new IllegalArgumentException("The entity and its id must not be null");
        }
        validator.validate(entity);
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
}
