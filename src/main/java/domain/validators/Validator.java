package domain.validators;

import exceptions.ValidationException;
import java.util.Objects;
/**
 * Validates an entity of type {@code T}.
 * Being a functional interface, a validation rule can be written as a lambda
 * and combined with other rules through {@link #andThen(Validator)}.
 *
 * @param <T> the type of the validated entity
 */
@FunctionalInterface
public interface Validator<T> {
    /**
     * Validates the given entity.
     *
     * @param entity the entity to validate
     * @throws ValidationException if the entity is not valid
     */
    void validate(T entity) throws ValidationException;
    /**
     * Composes this validator with another one: the returned validator first applies
     * this validator and, only if it succeeds, applies {@code other}.
     *
     * @param other the validator applied after this one, must not be null
     * @return a validator that applies both rules in order
     * @throws NullPointerException if {@code other} is null
     */
    default Validator<T> andThen(Validator<T> other) {
        Objects.requireNonNull(other);
        return entity->{
            validate(entity);
            other.validate(entity);
        };
    }
}
