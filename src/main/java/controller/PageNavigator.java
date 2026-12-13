package controller;

import util.paging.Page;

/**
 * The state of a paged list in the GUI: the current page (counted from 0) and the number of pages.
 * It is shared by the controllers that show a paged table, so that the rules of the "Next" and
 * "Previous" buttons and the text "Pagina x din y" are written once.
 */
final class PageNavigation {
    private int pageNumber = 0;
    private int totalPages = 1;

    int getPageNumber() {
        return pageNumber;
    }

    /** Goes back to the first page. */
    void reset() {
        pageNumber = 0;
    }

    boolean hasPrevious() {
        return pageNumber > 0;
    }

    boolean hasNext() {
        return pageNumber < totalPages - 1;
    }

    void previous() {
        if (hasPrevious()) {
            pageNumber--;
        }
    }

    void next() {
        if (hasNext()) {
            pageNumber++;
        }
    }

    /**
     * Updates the number of pages from the page that was just read. If the current page no longer exists
     * (e.g. the last element of the last page was deleted), it moves to the last page.
     *
     * @param page     the page that was read, with the total number of elements
     * @param pageSize the number of elements on a page
     * @return true if the current page was moved, so the caller must read the page again
     */
    boolean update(Page<?> page, int pageSize) {
        totalPages = Math.max(1, page.getTotalPages(pageSize));
        if (pageNumber >= totalPages) {
            pageNumber = totalPages - 1;
            return true;
        }
        return false;
    }

    /** @return the text for the label between the buttons, e.g. {@code Pagina 2 din 5} */
    String label() {
        return "Pagina " + (pageNumber + 1) + " din " + totalPages;
    }
}