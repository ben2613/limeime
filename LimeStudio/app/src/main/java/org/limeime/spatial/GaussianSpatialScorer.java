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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Gaussian key-level spatial scorer. Scores whole keys from tap (x,y); does not do in-key ⇡/−/⇣ bands.
 */
public final class GaussianSpatialScorer {

    public static final class ScoredCode {
        public final char code;
        /** Unnormalized Gaussian weight in (0, 1]. */
        public final double weight;

        public ScoredCode(char code, double weight) {
            this.code = code;
            this.weight = weight;
        }
    }

    private final int topK;
    private final double sigmaScale;

    public GaussianSpatialScorer() {
        this(5, 0.5);
    }

    /**
     * @param topK       max alternatives returned
     * @param sigmaScale σ as a fraction of mean key width (0.5 ≈ half-key)
     */
    public GaussianSpatialScorer(int topK, double sigmaScale) {
        this.topK = Math.max(1, topK);
        this.sigmaScale = sigmaScale <= 0 ? 0.5 : sigmaScale;
    }

    public List<ScoredCode> score(KeyGeometry geometry, float x, float y) {
        if (geometry == null || geometry.isEmpty()) return Collections.emptyList();
        double sigma = Math.max(1.0, geometry.getMeanKeyWidth() * sigmaScale);
        double twoSigmaSq = 2.0 * sigma * sigma;

        List<ScoredCode> scored = new ArrayList<>(geometry.getKeys().size());
        for (KeyGeometry.KeyInfo key : geometry.getKeys()) {
            double dx = x - key.centerX;
            double dy = y - key.centerY;
            double distSq = dx * dx + dy * dy;
            double w = Math.exp(-distSq / twoSigmaSq);
            scored.add(new ScoredCode(key.code, w));
        }
        scored.sort(Comparator.comparingDouble((ScoredCode s) -> s.weight).reversed());
        if (scored.size() > topK) {
            return new ArrayList<>(scored.subList(0, topK));
        }
        return scored;
    }
}
