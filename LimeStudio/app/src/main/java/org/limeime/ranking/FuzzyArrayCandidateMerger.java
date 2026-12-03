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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.limeime.data.Mapping;
import org.limeime.spatial.GaussianSpatialScorer;
import org.limeime.trie.ArrayTrie;

/**
 * P1 merger: keep SQL exact-path results, add Trie hits for last-key spatial alts, re-rank.
 * No beam / LM — last-keystroke ambiguity only.
 */
public final class FuzzyArrayCandidateMerger {

    private static final int PREFIX_LIMIT_PER_VARIANT = 24;

    private FuzzyArrayCandidateMerger() {}

    /**
     * @param composing   current composing code (exact path)
     * @param lastAlts    spatial scores for the last tap (may include the exact last char)
     * @param trie        array trie (may be empty → returns sqlResults unchanged)
     * @param sqlResults  candidates from {@code getMappingByCode}; never null
     * @return new list (does not mutate sqlResults)
     */
    public static List<Mapping> merge(String composing,
                                      List<GaussianSpatialScorer.ScoredCode> lastAlts,
                                      ArrayTrie trie,
                                      List<Mapping> sqlResults) {
        if (sqlResults == null) sqlResults = new ArrayList<>();
        if (composing == null || composing.isEmpty() || trie == null || trie.isEmpty()
                || lastAlts == null || lastAlts.isEmpty()) {
            return new ArrayList<>(sqlResults);
        }

        String exact = composing.toLowerCase(Locale.US);
        char lastExact = exact.charAt(exact.length() - 1);
        String prefix = exact.substring(0, exact.length() - 1);

        // word -> best ranked mapping (prefer exact path / higher score)
        Map<String, Ranked> byWord = new LinkedHashMap<>();

        for (Mapping m : sqlResults) {
            if (m == null || m.getWord() == null) continue;
            // Preserve special records (composing mark, has-more, emoji, etc.)
            if (isSpecialRecord(m)) {
                byWord.put(specialKey(m), new Ranked(m, 1.0, true, true));
                continue;
            }
            boolean exactCode = exact.equalsIgnoreCase(nullToEmpty(m.getCode()));
            byWord.put(m.getWord(), new Ranked(m, 1.0, exactCode, true));
        }

        for (GaussianSpatialScorer.ScoredCode alt : lastAlts) {
            if (alt.code == lastExact) continue; // already covered by SQL path
            String variant = prefix + alt.code;
            List<ArrayTrie.Entry> entries = trie.lookupExactAndPrefix(variant, PREFIX_LIMIT_PER_VARIANT);
            for (ArrayTrie.Entry e : entries) {
                Ranked existing = byWord.get(e.word);
                boolean exactCode = exact.equals(e.code);
                Ranked candidate = Ranked.fromTrie(e, alt.weight, exactCode);
                if (existing == null || candidate.betterThan(existing)) {
                    byWord.put(e.word, candidate);
                }
            }
        }

        List<Ranked> ranked = new ArrayList<>(byWord.values());
        ranked.sort(RANK_ORDER);

        List<Mapping> out = new ArrayList<>(ranked.size());
        Set<String> seenWords = new HashSet<>();
        for (Ranked r : ranked) {
            Mapping m = r.mapping;
            if (!isSpecialRecord(m)) {
                if (!seenWords.add(m.getWord())) continue;
            }
            out.add(m);
        }
        return out;
    }

    private static final Comparator<Ranked> RANK_ORDER = (a, b) -> {
        // Special SQL records (composing / has-more) keep relative front via fromSql flag + exactPath
        if (a.fromSql && isSpecialRecord(a.mapping) && !(b.fromSql && isSpecialRecord(b.mapping))) return -1;
        if (b.fromSql && isSpecialRecord(b.mapping) && !(a.fromSql && isSpecialRecord(a.mapping))) return 1;
        // Exact composing-code matches first
        if (a.exactCode != b.exactCode) return a.exactCode ? -1 : 1;
        // Short-code boost: shorter codes among exact matches
        int aLen = codeLen(a.mapping);
        int bLen = codeLen(b.mapping);
        if (a.exactCode && b.exactCode) {
            boolean aShort = aLen > 0 && aLen <= 2;
            boolean bShort = bLen > 0 && bLen <= 2;
            if (aShort != bShort) return aShort ? -1 : 1;
            if (aShort && bShort && aLen != bLen) return Integer.compare(aLen, bLen);
        }
        // Higher spatial path weight
        int cmp = Double.compare(b.pathWeight, a.pathWeight);
        if (cmp != 0) return cmp;
        // User score then basescore
        cmp = Integer.compare(b.mapping.getScore(), a.mapping.getScore());
        if (cmp != 0) return cmp;
        return Integer.compare(b.mapping.getBasescore(), a.mapping.getBasescore());
    };

    private static int codeLen(Mapping m) {
        String c = m.getCode();
        return c == null ? 0 : c.length();
    }

    private static boolean isSpecialRecord(Mapping m) {
        int t = m.getRecordType();
        return t == Mapping.RECORD_COMPOSING_CODE
                || t == Mapping.RECORD_HAS_MORE_RECORDS_MARK
                || t == Mapping.RECORD_EMOJI_WORD
                || t == Mapping.RECORD_CHINESE_PUNCTUATION_SYMBOL
                || t == Mapping.RECORD_RUNTIME_BUILT_PHRASE
                || t == Mapping.RECORD_RELATED_PHRASE
                || t == Mapping.RECORD_ENGLISH_SUGGESTION;
    }

    private static String specialKey(Mapping m) {
        return "__special_" + m.getRecordType() + "_" + System.identityHashCode(m);
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static final class Ranked {
        final Mapping mapping;
        final double pathWeight;
        final boolean exactCode;
        final boolean fromSql;

        Ranked(Mapping mapping, double pathWeight, boolean exactCode, boolean fromSql) {
            this.mapping = mapping;
            this.pathWeight = pathWeight;
            this.exactCode = exactCode;
            this.fromSql = fromSql;
        }

        static Ranked fromTrie(ArrayTrie.Entry e, double pathWeight, boolean exactCode) {
            Mapping m = new Mapping();
            m.setCode(e.code);
            m.setWord(e.word);
            m.setScore(e.score);
            m.setBasescore(e.basescore);
            if (exactCode) m.setExactMatchToCodeRecord();
            else m.setPartialMatchToCodeRecord();
            m.setHighLighted(exactCode);
            return new Ranked(m, pathWeight, exactCode, false);
        }

        boolean betterThan(Ranked other) {
            return RANK_ORDER.compare(this, other) < 0;
        }
    }
}
