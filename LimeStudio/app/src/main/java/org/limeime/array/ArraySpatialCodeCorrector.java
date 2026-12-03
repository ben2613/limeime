/*
 * Copyright 2026, The LimeIME Open Source Project — fork array code-correction
 */

package org.limeime.array;

import org.limeime.keyboard.LIMEBaseKeyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Picks an array root key from touch position and trie legality. Corrects the composed code
 * (last tap) rather than only widening the candidate bar.
 */
public final class ArraySpatialCodeCorrector {

    /** Minimum log-score gap before flipping when both candidates are trie-legal. */
    static final double BOTH_LEGAL_FLIP_MARGIN = 2.25;
    /** Minimum log-score gap when primary path is illegal but an alt is legal. */
    static final double RESCUE_FLIP_MARGIN = 0.85;
    static final double TRIE_CONTINUE_BONUS = 1.15;
    static final double TRIE_EXACT_BONUS = 0.55;
    static final double VERTICAL_PREFERENCE_FACTOR = 1.4;
    static final double VERTICAL_BAND = 0.28;

    public static final class KeyGeom {
        public final int code;
        public final int x;
        public final int y;
        public final int width;
        public final int height;

        public KeyGeom(int code, int x, int y, int width, int height) {
            this.code = code;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        static KeyGeom fromKey(LIMEBaseKeyboard.Key key) {
            if (key == null || key.codes == null || key.codes.length == 0) {
                return null;
            }
            return new KeyGeom(key.codes[0], key.x, key.y, key.width, key.height);
        }
    }

    private ArraySpatialCodeCorrector() {
    }

    public static int correct(int primaryCode, int touchX, int touchY, String composing,
                              List<LIMEBaseKeyboard.Key> layoutKeys,
                              ArrayCodeTrie trie, String imkeys) {
        List<KeyGeom> geoms = toGeoms(layoutKeys);
        return correctWithGeoms(primaryCode, touchX, touchY, composing, geoms, trie, imkeys);
    }

    static int correctWithGeoms(int primaryCode, int touchX, int touchY, String composing,
                                List<KeyGeom> layoutKeys, ArrayCodeTrie trie, String imkeys) {
        if (layoutKeys == null || layoutKeys.isEmpty() || trie == null) {
            return primaryCode;
        }
        if (!isComposingRoot(primaryCode, imkeys)) {
            return primaryCode;
        }

        KeyGeom primaryKey = findKeyForCode(layoutKeys, primaryCode);
        if (primaryKey == null) {
            return primaryCode;
        }

        Candidate best = scoreCandidate(primaryKey, primaryCode, touchX, touchY, composing, trie,
                primaryKey, true);
        Candidate primaryCand = best;

        for (KeyGeom key : layoutKeys) {
            if (key == null || key.code == primaryCode) continue;
            if (!isComposingRoot(key.code, imkeys)) continue;
            Candidate c = scoreCandidate(key, key.code, touchX, touchY, composing, trie,
                    primaryKey, false);
            if (c.score > best.score) {
                best = c;
            }
        }

        if (best.code == primaryCode) {
            return primaryCode;
        }

        boolean primaryLegal = trie.canContinue(codeAfterTap(composing, primaryCode));
        boolean altLegal = trie.canContinue(codeAfterTap(composing, best.code));
        double margin = best.score - primaryCand.score;

        if (primaryLegal && altLegal) {
            if (margin < BOTH_LEGAL_FLIP_MARGIN) {
                return primaryCode;
            }
        } else if (primaryLegal) {
            return primaryCode;
        } else if (altLegal) {
            if (margin < RESCUE_FLIP_MARGIN) {
                return primaryCode;
            }
        } else {
            return primaryCode;
        }
        return best.code;
    }

    static List<KeyGeom> toGeoms(List<LIMEBaseKeyboard.Key> keys) {
        List<KeyGeom> out = new ArrayList<>();
        if (keys == null) return out;
        for (LIMEBaseKeyboard.Key key : keys) {
            KeyGeom g = KeyGeom.fromKey(key);
            if (g != null) out.add(g);
        }
        return out;
    }

    static boolean isComposingRoot(int code, String imkeys) {
        if (code < ' ') {
            return false;
        }
        if (imkeys == null || imkeys.isEmpty()) {
            return false;
        }
        char ch = (char) code;
        return imkeys.toLowerCase(Locale.ROOT).indexOf(Character.toLowerCase(ch)) >= 0
                || ch == ',' || ch == '.';
    }

    private static KeyGeom findKeyForCode(List<KeyGeom> keys, int code) {
        for (KeyGeom key : keys) {
            if (key != null && key.code == code) {
                return key;
            }
        }
        return null;
    }

    private static String codeAfterTap(String composing, int code) {
        String base = composing == null ? "" : composing;
        return base + (char) code;
    }

    private static Candidate scoreCandidate(KeyGeom key, int code, int touchX, int touchY,
                                            String composing, ArrayCodeTrie trie,
                                            KeyGeom primaryKey, boolean isPrimary) {
        int cx = key.x + key.width / 2;
        int cy = key.y + key.height / 2;
        int dx = touchX - cx;
        int dy = touchY - cy;
        int sigmaX = Math.max(1, key.width / 2);
        int sigmaY = Math.max(1, key.height / 2);
        double spatial = -(dx * dx / (2.0 * sigmaX * sigmaX)
                + dy * dy / (2.0 * sigmaY * sigmaY));

        if (!isPrimary && primaryKey != null) {
            spatial *= verticalPreferenceFactor(primaryKey, key, touchX, touchY);
        }

        String next = codeAfterTap(composing, code);
        double score = spatial;
        if (trie.canContinue(next)) {
            score += TRIE_CONTINUE_BONUS;
            if (trie.hasExact(next)) {
                score += TRIE_EXACT_BONUS;
            }
        }
        return new Candidate(code, score);
    }

    /**
     * When touch Y is in the top/bottom band of the pressed key, prefer same-column neighbors
     * above/below (in-key q/a/z tiers without inventing new codes).
     */
    static double verticalPreferenceFactor(KeyGeom primary, KeyGeom candidate, int touchX, int touchY) {
        if (primary.height <= 0) return 1.0;
        double relY = (touchY - primary.y) / (double) primary.height;
        int primaryCx = primary.x + primary.width / 2;
        int candCx = candidate.x + candidate.width / 2;
        int colTol = Math.max(8, primary.width / 3);
        if (Math.abs(primaryCx - candCx) > colTol) {
            return 1.0;
        }
        int primaryCy = primary.y + primary.height / 2;
        int candCy = candidate.y + candidate.height / 2;
        if (relY < VERTICAL_BAND && candCy < primaryCy) {
            return VERTICAL_PREFERENCE_FACTOR;
        }
        if (relY > (1.0 - VERTICAL_BAND) && candCy > primaryCy) {
            return VERTICAL_PREFERENCE_FACTOR;
        }
        return 1.0;
    }

    private static final class Candidate {
        final int code;
        final double score;

        Candidate(int code, double score) {
            this.code = code;
            this.score = score;
        }
    }
}