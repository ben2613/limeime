package org.limeime.ranking;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;
import org.limeime.spatial.GaussianSpatialScorer;
import org.limeime.trie.ArrayTrie;

public class FuzzyBeamDecoderTest {

    @Test
    public void recoversNeighborPathAcrossTwoTaps() {
        ArrayTrie trie = new ArrayTrie();
        trie.insert("as", "兀", 1, 1);
        trie.insert("ad", "丁", 1, 1);

        // Tap1: clear 'a'; tap2: meant 's' but also 'd' likely
        List<List<GaussianSpatialScorer.ScoredCode>> taps = Arrays.asList(
                Collections.singletonList(new GaussianSpatialScorer.ScoredCode('a', 1.0)),
                Arrays.asList(
                        new GaussianSpatialScorer.ScoredCode('d', 0.9),
                        new GaussianSpatialScorer.ScoredCode('s', 0.8)));

        List<FuzzyBeamDecoder.PathHypothesis> paths = new FuzzyBeamDecoder().decode(taps, trie);
        assertFalse(paths.isEmpty());
        boolean hasAs = false;
        boolean hasAd = false;
        for (FuzzyBeamDecoder.PathHypothesis p : paths) {
            if ("as".equals(p.code)) hasAs = true;
            if ("ad".equals(p.code)) hasAd = true;
        }
        assertTrue(hasAs);
        assertTrue(hasAd);
    }

    @Test
    public void prunesImpossiblePrefixes() {
        ArrayTrie trie = new ArrayTrie();
        trie.insert("as", "兀", 1, 1);
        List<List<GaussianSpatialScorer.ScoredCode>> taps = Arrays.asList(
                Collections.singletonList(new GaussianSpatialScorer.ScoredCode('q', 1.0)),
                Collections.singletonList(new GaussianSpatialScorer.ScoredCode('q', 1.0)));
        assertTrue(new FuzzyBeamDecoder().decode(taps, trie).isEmpty());
    }
}
