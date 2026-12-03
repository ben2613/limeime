package org.limeime.ranking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;
import org.limeime.data.Mapping;
import org.limeime.trie.ArrayTrie;

public class CandidateRankerTest {

    @Test
    public void beamPathsInjectNeighborWordsUnderExact() {
        ArrayTrie trie = new ArrayTrie();
        trie.insert("as", "兀", 1, 1);
        trie.insert("ad", "丁", 5, 1);

        Mapping sql = new Mapping();
        sql.setCode("ad");
        sql.setWord("丁");
        sql.setScore(5);
        sql.setBasescore(1);
        sql.setExactMatchToCodeRecord();

        List<FuzzyBeamDecoder.PathHypothesis> paths = Arrays.asList(
                new FuzzyBeamDecoder.PathHypothesis("ad", 0.9),
                new FuzzyBeamDecoder.PathHypothesis("as", 0.8));

        List<Mapping> out = CandidateRanker.mergeBeam(
                "ad", paths, trie, new ArrayList<>(Collections.singletonList(sql)));
        assertEquals("丁", out.get(0).getWord());
        boolean hasWu = false;
        for (Mapping m : out) {
            if ("兀".equals(m.getWord())) hasWu = true;
        }
        assertTrue(hasWu);
    }
}
