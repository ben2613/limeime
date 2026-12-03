package org.limeime.spatial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class GaussianSpatialScorerTest {

    // 3 keys in a row: a @ (50,50), s @ (150,50), d @ (250,50); size 100x100
    private static KeyGeometry rowAsd() {
        return KeyGeometry.of(
                new KeyGeometry.KeyInfo('a', 50, 50, 100, 100),
                new KeyGeometry.KeyInfo('s', 150, 50, 100, 100),
                new KeyGeometry.KeyInfo('d', 250, 50, 100, 100));
    }

    @Test
    public void centerTap_ranksPrimaryFirst() {
        GaussianSpatialScorer scorer = new GaussianSpatialScorer(3, 0.5);
        List<GaussianSpatialScorer.ScoredCode> ranked = scorer.score(rowAsd(), 150, 50);
        assertFalse(ranked.isEmpty());
        assertEquals('s', ranked.get(0).code);
    }

    @Test
    public void offCenterTowardNeighbor_promotesNeighbor() {
        GaussianSpatialScorer scorer = new GaussianSpatialScorer(3, 0.5);
        // Tap between s and d, closer to d
        List<GaussianSpatialScorer.ScoredCode> ranked = scorer.score(rowAsd(), 220, 50);
        assertEquals('d', ranked.get(0).code);
        boolean hasS = false;
        for (GaussianSpatialScorer.ScoredCode c : ranked) {
            if (c.code == 's') hasS = true;
        }
        assertTrue(hasS);
        assertTrue(ranked.get(0).weight >= ranked.get(1).weight);
    }

    @Test
    public void emptyGeometry_returnsEmpty() {
        assertTrue(new GaussianSpatialScorer().score(KeyGeometry.of(), 10, 10).isEmpty());
        assertTrue(new GaussianSpatialScorer().score(null, 10, 10).isEmpty());
    }
}
