package com.parcelhub.quote;

import java.util.ArrayList;
import java.util.List;

/**
 * PATTERN: Strategy — ConcreteStrategy: balances price and speed.
 * score = 0.6 * (cost / cheapest cost) + 0.4 * ((days + 1) / (fastest days + 1)); lower is better.
 */
public class BestValueStrategy implements QuoteSelectionStrategy {
    @Override
    public String getName() {
        return "Best value (price + speed)";
    }

    public double score(Quote q, double minCost, int minDays) {
        return 0.6 * (q.getCost() / minCost) + 0.4 * ((q.getEstimatedDays() + 1.0) / (minDays + 1.0));
    }

    @Override
    public List<Quote> rank(List<Quote> quotes) {
        List<Quote> sorted = new ArrayList<>(quotes);
        if (sorted.isEmpty()) return sorted;
        double minCost = Double.MAX_VALUE;
        int minDays = Integer.MAX_VALUE;
        for (Quote q : sorted) {
            minCost = Math.min(minCost, q.getCost());
            minDays = Math.min(minDays, q.getEstimatedDays());
        }
        final double mc = minCost;
        final int md = minDays;
        sorted.sort((a, b) -> Double.compare(score(a, mc, md), score(b, mc, md)));
        return sorted;
    }

    @Override
    public String toString() {
        return getName();
    }
}
