package util.paging;

import java.util.List;

public class Page<E> {
    private final List<E> elementsOnPage;
    private final int totalNumberOfElements;

    public Page(List<E> elementsOnPage, int totalNumberOfElements) {
        this.elementsOnPage = List.copyOf(elementsOnPage);
        this.totalNumberOfElements = totalNumberOfElements;
    }

    public List<E> getElementsOnPage() { return elementsOnPage; }
    public int getTotalNumberOfElements() { return totalNumberOfElements; }

    /** @return the number of pages, 0 if there are no elements */
    public int getTotalPages(int pageSize) {
        if (pageSize <= 0) {
            throw new IllegalArgumentException("The page size must be greater than 0, but it is " + pageSize);
        }
        return (int) ((totalNumberOfElements + (long) pageSize - 1) / pageSize);
    }
}