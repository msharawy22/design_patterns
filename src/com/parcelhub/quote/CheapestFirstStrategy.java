package com.parcelhub.quote;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** PATTERN: Strategy — ConcreteStrategy: lowest total price first, faster wins ties. */
public class CheapestFirstStrategy implements QuoteSelectionStrategy {
    @Override
    public String getName() {
        return "Cheapest first";
    }

    @Override
    public List<Quote> rank(List<Quote> quotes) {
        List<Quote> sorted = new ArrayList<>(quotes);
        sorted.sort(Comparator.comparingDouble(Quote::getCost).thenComparingInt(Quote::getEstimatedDays));
        return sorted;
    }

    @Override
    public String toString() {
        return getName();
    }
}
