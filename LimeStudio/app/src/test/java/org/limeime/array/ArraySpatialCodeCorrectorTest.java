package org.limeime.array;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

public class ArraySpatialCodeCorrectorTest {

    private static final String IMKEYS = "qazwsxedcrfvtgbyhnujmik,ol.p;/";
    private static final ArrayCorrectionConfig CFG = ArrayCorrectionConfig.defaults();

    /** Two adjacent keys in one row: q (left) and w (right), 100×80 px, gap 10. */
    private static List<ArraySpatialCodeCorrector.KeyGeom> qwRow() {
        return Arrays.asList(
                new ArraySpatialCodeCorrector.KeyGeom('q', 0, 80, 100, 80),
                new ArraySpatialCodeCorrector.KeyGeom('w', 110, 80, 100, 80));
    }

  private static ArrayCodeTrie trieWithCodes(String... codes) {
        HashSet<String> prefixes = new HashSet<>();
        HashSet<String> exact = new HashSet<>();
        for (String code : codes) {
            exact.add(code);
            for (int i = 1; i <= code.length(); i++) {
                prefixes.add(code.substring(0, i));
            }
        }
        return new ArrayCodeTrie(prefixes, exact);
    }

    @Test
    public void centerTapOnPrimary_unchanged() {
        List<ArraySpatialCodeCorrector.KeyGeom> keys = qwRow();
        ArrayCodeTrie trie = trieWithCodes("qa", "wa", "qs");
        int cx = 50;
        int cy = 120;
        assertEquals('q', ArraySpatialCodeCorrector.correctWithGeoms('q', cx, cy, "", keys, trie, IMKEYS, CFG));
    }

    @Test
    public void edgeTapTowardNeighbor_correctsWhenTriePrefersNeighbor() {
        List<ArraySpatialCodeCorrector.KeyGeom> keys = qwRow();
        // After "h", only "hw" is legal in trie; "hq" is not.
        ArrayCodeTrie trie = trieWithCodes("hw", "ha");
        int edgeTowardW = 95;
        int y = 120;
        assertEquals('w', ArraySpatialCodeCorrector.correctWithGeoms('q', edgeTowardW, y, "h", keys, trie, IMKEYS, CFG));
    }

    @Test
    public void bothTrieLegal_keepsPrimaryOnSmallEdgeBias() {
        List<ArraySpatialCodeCorrector.KeyGeom> keys = qwRow();
        ArrayCodeTrie trie = trieWithCodes("qa", "wa");
        int slightEdge = 88;
        assertEquals('q', ArraySpatialCodeCorrector.correctWithGeoms('q', slightEdge, 120, "", keys, trie, IMKEYS, CFG));
    }

    @Test
    public void illegalPrimary_rescuesWhenNeighborClearlyCloser() {
        List<ArraySpatialCodeCorrector.KeyGeom> keys = qwRow();
        ArrayCodeTrie trie = trieWithCodes("wa");
        int deepTowardW = 105;
        assertEquals('w', ArraySpatialCodeCorrector.correctWithGeoms('q', deepTowardW, 120, "", keys, trie, IMKEYS, CFG));
    }
}