package com.magMan.persistence;

import java.util.List;

/**
 * Wraps a single page of entity results alongside the total matching record count
 * for server-side pagination across any entity type.
 *
 * @param <T> the entity type contained in the paginated result
 */
public class PaginatedResult<T> {
    private final List<T> items;
    private final long totalCount;

    /**
     * Instantiates a new PaginatedResult.
     *
     * @param items      the ordered list of entities for the current page
     * @param totalCount the total number of matching records/groups across all pages
     */
    public PaginatedResult(List<T> items, long totalCount) {
        this.items = items;
        this.totalCount = totalCount;
    }

    /**
     * Gets the list of entities for the current page.
     *
     * @return the current page items
     */
    public List<T> getItems() {
        return items;
    }

    /**
     * Gets the total count of matching records across all pages.
     *
     * @return the total matching count
     */
    public long getTotalCount() {
        return totalCount;
    }
}
