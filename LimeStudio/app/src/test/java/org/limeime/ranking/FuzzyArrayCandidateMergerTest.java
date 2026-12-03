package org.limeime.ranking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;
import org.limeime.data.Mapping;
import org.limeime.spatial.GaussianSpatialScorer;
import org.limeime.trie.ArrayTrie;

public class FuzzyArrayCandidateMergerTest {

    @Test
    public void emptyTrieOrAlts_returnsSqlUnchanged() {
        Mapping m = mapping("a", "日", 1, 1);
        List<Mapping> sql = Arrays.asList(m);
        List<Mapping> out = FuzzyArrayCandidateMerger.merge(
                "a", Arrays.asList(new GaussianSpatialScorer.ScoredCode('s', 0.9)),
                new ArrayTrie(), sql);
        assertEquals(1, out.size());
        assertEquals("日", out.get(0).getWord());
    }

    @Test
    public void lastKeyAlt_injectsNeighborCodeCandidates() {
        ArrayTrie trie = new ArrayTrie();
        trie.insert("a", "日", 1, 5);
        trie.insert("s", "尸", 9, 5); // mistype a→s neighbor

        Mapping sqlHit = mapping("a", "日", 1, 5);
        List<Mapping> sql = new ArrayList<>();
        sql.add(sqlHit);

        // User composing is "a" but spatial says 's' is also likely
        List<GaussianSpatialScorer.ScoredCode> alts = Arrays.asList(
                new GaussianSpatialScorer.ScoredCode('a', 0.8),
                new GaussianSpatialScorer.ScoredCode('s', 0.7));

        List<Mapping> out = FuzzyArrayCandidateMerger.merge("a", alts, trie, sql);
        assertTrue(out.size() >= 2);
        assertEquals("日", out.get(0).getWord()); // exact path stays first
        boolean hasShi = false;
        for (Mapping m : out) {
            if ("尸".equals(m.getWord())) hasShi = true;
        }
        assertTrue(hasShi);
    }

    @Test
    public void shortCodeBoost_amongExactMatches() {
        ArrayTrie trie = new ArrayTrie();
        trie.insert("z", "dummy", 0, 0); // non-empty so merger re-ranks
        Mapping longCode = mapping("as", "明", 0, 1);
        Mapping shortCode = mapping("a", "日", 0, 1);
        List<Mapping> sql = Arrays.asList(longCode, shortCode);
        List<Mapping> out = FuzzyArrayCandidateMerger.merge(
                "a",
                Arrays.asList(new GaussianSpatialScorer.ScoredCode('a', 1.0)),
                trie,
                sql);
        // exact code "a" should rank above partial "as" when composing is "a"
        assertEquals("日", out.get(0).getWord());
    }

    private static Mapping mapping(String code, String word, int score, int basescore) {
        Mapping m = new Mapping();
        m.setCode(code);
        m.setWord(word);
        m.setScore(score);
        m.setBasescore(basescore);
        m.setExactMatchToCodeRecord();
        return m;
    }
}
