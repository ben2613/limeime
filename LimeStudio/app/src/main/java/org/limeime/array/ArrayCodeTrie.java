/*
 * Copyright 2026, The LimeIME Open Source Project — fork array code-correction
 */

package org.limeime.array;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.limeime.limedb.LimeDB;

import java.util.HashSet;
import java.util.Locale;

/**
 * Prefix cache of legal {@code array} mapping codes for spatial code correction.
 * Rebuilt when the array table is cleared or the LimeDB cache is reset.
 */
public final class ArrayCodeTrie {

    public static final ArrayCodeTrie EMPTY = new ArrayCodeTrie(new HashSet<>(), new HashSet<>());

    private final HashSet<String> continuablePrefixes;
    private final HashSet<String> exactCodes;

    public ArrayCodeTrie(HashSet<String> continuablePrefixes, HashSet<String> exactCodes) {
        this.continuablePrefixes = continuablePrefixes;
        this.exactCodes = exactCodes;
    }

    public static ArrayCodeTrie buildFromDatabase(SQLiteDatabase db, String table) {
        HashSet<String> prefixes = new HashSet<>();
        HashSet<String> exact = new HashSet<>();
        if (db == null || table == null) {
            return new ArrayCodeTrie(prefixes, exact);
        }
        try (Cursor cursor = db.rawQuery(
                "SELECT DISTINCT " + LimeDB.FIELD_CODE + " FROM " + table, null)) {
            if (cursor == null) {
                return new ArrayCodeTrie(prefixes, exact);
            }
            while (cursor.moveToNext()) {
                String code = cursor.getString(0);
                if (code == null) continue;
                code = code.toLowerCase(Locale.ROOT);
                if (code.isEmpty()) continue;
                exact.add(code);
                for (int i = 1; i <= code.length(); i++) {
                    prefixes.add(code.substring(0, i));
                }
            }
        }
        return new ArrayCodeTrie(prefixes, exact);
    }

  /** True if any shipped mapping code starts with {@code prefix} (case-insensitive). */
    public boolean canContinue(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return true;
        }
        return continuablePrefixes.contains(prefix.toLowerCase(Locale.ROOT));
    }

    public boolean hasExact(String code) {
        if (code == null || code.isEmpty()) {
            return false;
        }
        return exactCodes.contains(code.toLowerCase(Locale.ROOT));
    }
}