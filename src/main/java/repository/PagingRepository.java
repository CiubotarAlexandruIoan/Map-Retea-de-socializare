package repository;

import domain.Entity;
import util.paging.Page;
import util.paging.Pageable;

public interface PagingRepository<ID, E extends Entity<ID>> extends Repository<ID, E> {
    /**
     * Returns one page of entities, ordered by id, together with the total number of entities.
     *
     * @param pageable which page to return and how large it is (must not be null)
     * @return the page; its list is empty if the requested page is after the last one
     * @throws IllegalArgumentException if {@code pageable} is null
     */
    Page<E> findAllOnPage(Pageable pageable);
}