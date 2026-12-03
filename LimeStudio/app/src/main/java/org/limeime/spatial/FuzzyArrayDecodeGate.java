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

package org.limeime.spatial;

import org.limeime.global.LIME;

/**
 * P0 gate for Array soft-keyboard fuzzy decode. Pure predicates — no Android deps.
 */
public final class FuzzyArrayDecodeGate {

    private FuzzyArrayDecodeGate() {}

    /**
     * True only when spatial/Trie enhancement may run.
     *
     * @param prefOn          fuzzy_array_decode preference
     * @param activeIM        current IM code
     * @param englishOnly     English mode
     * @param physicalPressed physical / hardware key path
     * @param softKeyboard    IM keyboard config (e.g. {@code arraynum}); not XML id
     * @param x               touch x (0 with y==0 means missing / synthetic)
     * @param y               touch y
     */
    public static boolean isArmed(boolean prefOn, String activeIM, boolean englishOnly,
                                  boolean physicalPressed, String softKeyboard, int x, int y) {
        if (!prefOn || englishOnly || physicalPressed) return false;
        if (!LIME.IM_ARRAY.equals(activeIM)) return false;
        if (x == 0 && y == 0) return false;
        if (softKeyboard == null || softKeyboard.isEmpty()) return false;
        // arraynum / lime_array style; exclude phonenum / phone (Array10 layouts)
        if (softKeyboard.contains("phone")) return false;
        return softKeyboard.contains("array");
    }
}
