package util.paging;

public class Pageable {
    private final int pageNumber;
    private final int pageSize;

    /**
     * @param pageNumber the number of the page, counted from 0 (must not be negative)
     * @param pageSize   the maximum number of elements on a page (must be greater than 0)
     * @throws IllegalArgumentException if {@code pageNumber < 0} or {@code pageSize <= 0}
     */
    public Pageable(int pageNumber, int pageSize) {
        if (pageNumber < 0) {
            throw new IllegalArgumentException("The page number must not be negative, but it is " + pageNumber);
        }
        if (pageSize <= 0) {
            throw new IllegalArgumentException("The page size must be greater than 0, but it is " + pageSize);
        }
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
    }

    public int getPageNumber() { return pageNumber; }
    public int getPageSize()   { return pageSize; }

    /** @return {@code pageNumber * pageSize}, computed as a long so it cannot overflow */
    public long getOffset() {
        return (long) pageNumber * pageSize;
    }
}