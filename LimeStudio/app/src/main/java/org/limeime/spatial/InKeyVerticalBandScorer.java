/*
 *
 *  *
 *  **    Copyright 2026, The LimeIME Open Source Project
 *  **
 *  **    Project Url: http://github.com/lime-ime/limeime/
 *  **
 *  **    This program is free software: you can redistribute it and/or modify
 *  **    it under the terms of the GNU General Public License as published by
 *  **    the Free Software Foundation, either version 3 of the License, or
 *  **    (at your option) any later version.
 *  *
 *  **    This program is distributed in the hope that it will be useful,
 *  **    but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  **    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  **    GNU General Public License for more details.
 *  *
 *  **    You should have received a copy of the GNU General Public License
 *  **    along with this program.  If not, see <http://www.gnu.org/licenses/>.
 *  *
 *
 */

package org.limeime.spatial;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * P1b: within the nearest key, use Y thirds (⇡ / − / ⇣) to boost same-column vertical neighbors.
 * Does not invent new codes — only reweights keys already in the layout (q/a/z style columns).
 */
public final class InKeyVerticalBandScorer {

    public enum Band { TOP, MID, BOTTOM }

    private final int topK;
    /** Extra weight multiplied onto the vertical neighbor in the indicated band. */
    private final double neighborBoost;

    public InKeyVerticalBandScorer() {
        this(5, 1.75);
    }

    public InKeyVerticalBandScorer(int topK, double neighborBoost) {
        this.topK = Math.max(1, topK);
        this.neighborBoost = neighborBoost <= 0 ? 1.75 : neighborBoost;
    }

    /**
     * @param base optional Gaussian scores to merge with; may be empty
     */
    public List<GaussianSpatialScorer.ScoredCode> score(KeyGeometry geometry, float x, float y,
                                                        List<GaussianSpatialScorer.ScoredCode> base) {
        Map<Character, Double> weights = new HashMap<>();
        if (base != null) {
            for (GaussianSpatialScorer.ScoredCode s : base) {
                weights.put(s.code, s.weight);
            }
        }
        if (geometry == null || geometry.isEmpty()) {
            return toSortedList(weights);
        }

        KeyGeometry.KeyInfo nearest = nearestKey(geometry, x, y);
        if (nearest == null) return toSortedList(weights);

        Band band = bandForY(nearest, y);
        KeyGeometry.KeyInfo above = verticalNeighbor(geometry, nearest, true);
        KeyGeometry.KeyInfo below = verticalNeighbor(geometry, nearest, false);

        // Ensure primary key has at least a solid mid weight
        bump(weights, nearest.code, 1.0);

        if (band == Band.TOP && above != null) {
            bump(weights, above.code, neighborBoost);
            bump(weights, nearest.code, 0.85);
        } else if (band == Band.BOTTOM && below != null) {
            bump(weights, below.code, neighborBoost);
            bump(weights, nearest.code, 0.85);
        } else {
            // mid: slight demote of vertical neighbors already present from Gaussian
            if (above != null) bump(weights, above.code, 0.6);
            if (below != null) bump(weights, below.code, 0.6);
            bump(weights, nearest.code, 1.15);
        }

        return toSortedList(weights);
    }

    public static Band bandForY(KeyGeometry.KeyInfo key, float y) {
        float top = key.centerY - key.height / 2f;
        float rel = key.height <= 0 ? 0.5f : (y - top) / key.height;
        if (rel < 0.33f) return Band.TOP;
        if (rel > 0.67f) return Band.BOTTOM;
        return Band.MID;
    }

    static KeyGeometry.KeyInfo nearestKey(KeyGeometry geometry, float x, float y) {
        KeyGeometry.KeyInfo best = null;
        double bestDist = Double.POSITIVE_INFINITY;
        for (KeyGeometry.KeyInfo k : geometry.getKeys()) {
            double dx = x - k.centerX;
            double dy = y - k.centerY;
            double d = dx * dx + dy * dy;
            if (d < bestDist) {
                bestDist = d;
                best = k;
            }
        }
        return best;
    }

    /**
     * Same-column neighbor: closest key with similar centerX and centerY above/below.
     */
    static KeyGeometry.KeyInfo verticalNeighbor(KeyGeometry geometry, KeyGeometry.KeyInfo key, boolean above) {
        KeyGeometry.KeyInfo best = null;
        double bestDy = Double.POSITIVE_INFINITY;
        float xTol = Math.max(1f, key.width * 0.4f);
        for (KeyGeometry.KeyInfo k : geometry.getKeys()) {
            if (k.code == key.code) continue;
            if (Math.abs(k.centerX - key.centerX) > xTol) continue;
            float dy = k.centerY - key.centerY;
            if (above) {
                if (dy >= -1f) continue; // must be above
                double ady = -dy;
                if (ady < bestDy) {
                    bestDy = ady;
                    best = k;
                }
            } else {
                if (dy <= 1f) continue;
                if (dy < bestDy) {
                    bestDy = dy;
                    best = k;
                }
            }
        }
        return best;
    }

    private static void bump(Map<Character, Double> weights, char code, double factor) {
        Double cur = weights.get(code);
        if (cur == null) weights.put(code, factor);
        else weights.put(code, cur * factor);
    }

    private List<GaussianSpatialScorer.ScoredCode> toSortedList(Map<Character, Double> weights) {
        List<GaussianSpatialScorer.ScoredCode> out = new ArrayList<>(weights.size());
        for (Map.Entry<Character, Double> e : weights.entrySet()) {
            out.add(new GaussianSpatialScorer.ScoredCode(e.getKey(), e.getValue()));
        }
        out.sort(Comparator.comparingDouble((GaussianSpatialScorer.ScoredCode s) -> s.weight).reversed());
        if (out.size() > topK) return new ArrayList<>(out.subList(0, topK));
        return out;
    }
}
