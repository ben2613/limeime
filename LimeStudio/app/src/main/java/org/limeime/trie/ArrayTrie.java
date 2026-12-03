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

package org.limeime.trie;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Prefix trie over active {@code array} table codes. Cache of user DB — rebuild on import / table switch.
 */
public final class ArrayTrie {

    public static final class Entry {
        public final String code;
        public final String word;
        public final int score;
        public final int basescore;

        public Entry(String code, String word, int score, int basescore) {
            this.code = code;
            this.word = word;
            this.score = score;
            this.basescore = basescore;
        }
    }

    private static final class Node {
        final Map<Character, Node> children = new HashMap<>();
        final List<Entry> exact = new ArrayList<>();
    }

    private final Node root = new Node();
    private int size;

    public synchronized void clear() {
        root.children.clear();
        root.exact.clear();
        size = 0;
    }

    public synchronized int size() {
        return size;
    }

    public synchronized boolean isEmpty() {
        return size == 0;
    }

    public synchronized void insert(String code, String word, int score, int basescore) {
        if (code == null || code.isEmpty() || word == null || word.isEmpty()) return;
        String c = code.toLowerCase(Locale.US);
        Node n = root;
        for (int i = 0; i < c.length(); i++) {
            char ch = c.charAt(i);
            Node next = n.children.get(ch);
            if (next == null) {
                next = new Node();
                n.children.put(ch, next);
            }
            n = next;
        }
        n.exact.add(new Entry(c, word, score, basescore));
        size++;
    }

    /** Exact-code entries only. */
    public synchronized List<Entry> lookupExact(String code) {
        Node n = findNode(code);
        if (n == null || n.exact.isEmpty()) return Collections.emptyList();
        return new ArrayList<>(n.exact);
    }

    /** True if {@code code} is a node in the trie (exact or prefix of longer codes). */
    public synchronized boolean hasPrefix(String code) {
        return findNode(code) != null;
    }

    /**
     * Exact matches for {@code code}, then up to {@code prefixLimit} entries under the prefix
     * (descendants), for candidate expansion.
     */
    public synchronized List<Entry> lookupExactAndPrefix(String code, int prefixLimit) {
        Node n = findNode(code);
        if (n == null) return Collections.emptyList();
        List<Entry> out = new ArrayList<>(n.exact);
        if (prefixLimit > 0) {
            collectDescendants(n, out, prefixLimit + out.size());
        }
        return out;
    }

    private Node findNode(String code) {
        if (code == null || code.isEmpty()) return null;
        String c = code.toLowerCase(Locale.US);
        Node n = root;
        for (int i = 0; i < c.length(); i++) {
            n = n.children.get(c.charAt(i));
            if (n == null) return null;
        }
        return n;
    }

    private void collectDescendants(Node n, List<Entry> out, int limit) {
        if (out.size() >= limit) return;
        for (Node child : n.children.values()) {
            for (Entry e : child.exact) {
                if (out.size() >= limit) return;
                out.add(e);
            }
            collectDescendants(child, out, limit);
            if (out.size() >= limit) return;
        }
    }
}
