package com.magMan.scryfall;

/**
 * Represents a single filter chip (e.g., [IS/NOT] Human connected via [AND/OR]).
 */
public class SearchFilterTerm {
    private String value;
    private boolean negated;     // false = IS, true = NOT
    private boolean joinWithOr;  // false = AND with previous, true = OR with previous

    public SearchFilterTerm() {
    }

    public SearchFilterTerm(String value, boolean negated, boolean joinWithOr) {
        this.value = value;
        this.negated = negated;
        this.joinWithOr = joinWithOr;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public boolean isNegated() {
        return negated;
    }

    public void setNegated(boolean negated) {
        this.negated = negated;
    }

    public boolean isJoinWithOr() {
        return joinWithOr;
    }

    public void setJoinWithOr(boolean joinWithOr) {
        this.joinWithOr = joinWithOr;
    }
}