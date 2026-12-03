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

package org.limeime.ranking;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.limeime.spatial.GaussianSpatialScorer;
import org.limeime.trie.ArrayTrie;

/**
 * P2: beam over per-tap spatial alts, pruned by Trie prefixes. No LM (β is P3).
 */
public final class FuzzyBeamDecoder {

    public static final class PathHypothesis {
        public final String code;
        /** Product of per-tap spatial weights (α). */
        public final double pathWeight;

        public PathHypothesis(String code, double pathWeight) {
            this.code = code;
            this.pathWeight = pathWeight;
        }
    }

    private final int beamWidth;
    private final int altsPerTap;

    public FuzzyBeamDecoder() {
        this(8, 4);
    }

    public FuzzyBeamDecoder(int beamWidth, int altsPerTap) {
        this.beamWidth = Math.max(1, beamWidth);
        this.altsPerTap = Math.max(1, altsPerTap);
    }

    /**
     * @param perTapAlts one scored-alt list per composing keystroke (same length as composing)
     * @param trie       array trie for prefix pruning + existence
     */
    public List<PathHypothesis> decode(List<List<GaussianSpatialScorer.ScoredCode>> perTapAlts,
                                       ArrayTrie trie) {
        List<PathHypothesis> empty = new ArrayList<>();
        if (perTapAlts == null || perTapAlts.isEmpty() || trie == null || trie.isEmpty()) {
            return empty;
        }

        List<PathHypothesis> beam = new ArrayList<>();
        beam.add(new PathHypothesis("", 1.0));

        for (List<GaussianSpatialScorer.ScoredCode> alts : perTapAlts) {
            if (alts == null || alts.isEmpty()) return empty;
            List<PathHypothesis> next = new ArrayList<>();
            int limit = Math.min(altsPerTap, alts.size());
            for (PathHypothesis hyp : beam) {
                for (int i = 0; i < limit; i++) {
                    GaussianSpatialScorer.ScoredCode alt = alts.get(i);
                    String code = hyp.code + alt.code;
                    if (!trie.hasPrefix(code)) continue;
                    next.add(new PathHypothesis(code, hyp.pathWeight * Math.max(1e-6, alt.weight)));
                }
            }
            if (next.isEmpty()) return empty;
            next.sort(Comparator.comparingDouble((PathHypothesis p) -> p.pathWeight).reversed());
            beam = next.size() > beamWidth ? new ArrayList<>(next.subList(0, beamWidth)) : next;
        }

        // Dedupe by code, keep best weight
        Map<String, PathHypothesis> best = new HashMap<>();
        for (PathHypothesis p : beam) {
            PathHypothesis prev = best.get(p.code);
            if (prev == null || p.pathWeight > prev.pathWeight) best.put(p.code, p);
        }
        List<PathHypothesis> out = new ArrayList<>(best.values());
        out.sort(Comparator.comparingDouble((PathHypothesis p) -> p.pathWeight).reversed());
        return out;
    }

    /** Normalize composing for comparison. */
    public static String norm(String code) {
        return code == null ? "" : code.toLowerCase(Locale.US);
    }
}
