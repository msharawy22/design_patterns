package com.parcelhub.quote;

import java.util.List;

/**
 * PATTERN: Strategy (Behavioral) — Strategy.
 * <p>
 * Sellers rank courier offers differently (cheapest, fastest, best balance). The
 * comparison service does not know the ranking algorithm; the user picks one at run time.
 */
public interface QuoteSelectionStrategy {
    String getName();

    /** Returns a new list ordered best-first; the first element is the recommended quote. */
    List<Quote> rank(List<Quote> quotes);
}
