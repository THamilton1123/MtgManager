package com.magMan.persistence;

import com.magMan.entity.Card;
import java.util.List;

/**
 * Wraps a single page of Card results alongside the total matching record count
 * for server-side pagination.
 */
public class PaginatedCollectionResult {
    private final List<Card> cards;
    private final long totalCount;

    public PaginatedCollectionResult(List<Card> cards, long totalCount) {
        this.cards = cards;
        this.totalCount = totalCount;
    }

    public List<Card> getCards() {
        return cards;
    }

    public long getTotalCount() {
        return totalCount;
    }
}