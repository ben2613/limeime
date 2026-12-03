package org.limeime.trie;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class ArrayTrieTest {

    @Test
    public void exactAndPrefixLookup() {
        ArrayTrie trie = new ArrayTrie();
        trie.insert("a", "日", 1, 10);
        trie.insert("s", "尸", 2, 9);
        trie.insert("as", "明", 3, 8);
        trie.insert("ad", "時", 0, 7);

        List<ArrayTrie.Entry> exact = trie.lookupExact("a");
        assertEquals(1, exact.size());
        assertEquals("日", exact.get(0).word);

        List<ArrayTrie.Entry> prefix = trie.lookupExactAndPrefix("a", 10);
        assertTrue(prefix.size() >= 3); // 日 + 明 + 時
    }

    @Test
    public void clearResets() {
        ArrayTrie trie = new ArrayTrie();
        trie.insert("a", "日", 0, 0);
        trie.clear();
        assertTrue(trie.isEmpty());
        assertTrue(trie.lookupExact("a").isEmpty());
    }
}
