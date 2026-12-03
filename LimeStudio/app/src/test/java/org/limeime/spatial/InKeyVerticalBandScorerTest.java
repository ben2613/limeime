package org.limeime.spatial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.List;

import org.junit.Test;

public class InKeyVerticalBandScorerTest {

    // Column: q (top), a (mid), z (bottom) — Array 1⇡/1−/1⇣
    private static KeyGeometry columnQaz() {
        return KeyGeometry.of(
                new KeyGeometry.KeyInfo('q', 50, 50, 100, 100),
                new KeyGeometry.KeyInfo('a', 50, 150, 100, 100),
                new KeyGeometry.KeyInfo('z', 50, 250, 100, 100));
    }

    @Test
    public void topOfMidKey_boostsUpperNeighbor() {
        InKeyVerticalBandScorer scorer = new InKeyVerticalBandScorer(5, 2.0);
        // Inside 'a' key, near top edge (band TOP)
        List<GaussianSpatialScorer.ScoredCode> ranked =
                scorer.score(columnQaz(), 50, 110, Collections.emptyList());
        assertEquals(InKeyVerticalBandScorer.Band.TOP,
                InKeyVerticalBandScorer.bandForY(columnQaz().getKeys().get(1), 110));
        assertEquals('q', ranked.get(0).code);
    }

    @Test
    public void bottomOfMidKey_boostsLowerNeighbor() {
        InKeyVerticalBandScorer scorer = new InKeyVerticalBandScorer(5, 2.0);
        List<GaussianSpatialScorer.ScoredCode> ranked =
                scorer.score(columnQaz(), 50, 190, Collections.emptyList());
        assertEquals(InKeyVerticalBandScorer.Band.BOTTOM,
                InKeyVerticalBandScorer.bandForY(columnQaz().getKeys().get(1), 190));
        assertEquals('z', ranked.get(0).code);
    }

    @Test
    public void midBand_keepsPrimaryFirst() {
        InKeyVerticalBandScorer scorer = new InKeyVerticalBandScorer(5, 2.0);
        List<GaussianSpatialScorer.ScoredCode> ranked =
                scorer.score(columnQaz(), 50, 150, Collections.emptyList());
        assertEquals('a', ranked.get(0).code);
        assertTrue(ranked.size() >= 1);
    }
}
