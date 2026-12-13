package com.parcelhub.quote;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** PATTERN: Strategy — ConcreteStrategy: fewest transit days first, cheaper wins ties. */
public class FastestFirstStrategy implements QuoteSelectionStrategy {
    @Override
    public String getName() {
        return "Fastest first";
    }

    @Override
    public List<Quote> rank(List<Quote> quotes) {
        List<Quote> sorted = new ArrayList<>(quotes);
        sorted.sort(Comparator.comparingInt(Quote::getEstimatedDays).thenComparingDouble(Quote::getCost));
        return sorted;
    }

    @Override
    public String toString() {
        return getName();
    }
}
