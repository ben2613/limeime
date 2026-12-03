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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Layout-derived key centers/sizes for spatial scoring. Built from the loaded Keyboard, not a fixed grid.
 */
public final class KeyGeometry {

    public static final class KeyInfo {
        /** Lowercase IM code character (array alphabet). */
        public final char code;
        public final float centerX;
        public final float centerY;
        public final float width;
        public final float height;

        public KeyInfo(char code, float centerX, float centerY, float width, float height) {
            this.code = Character.toLowerCase(code);
            this.centerX = centerX;
            this.centerY = centerY;
            this.width = width;
            this.height = height;
        }
    }

    private final List<KeyInfo> keys;
    private final float meanKeyWidth;

    public KeyGeometry(List<KeyInfo> keys) {
        this.keys = Collections.unmodifiableList(new ArrayList<>(keys));
        float sum = 0f;
        for (KeyInfo k : this.keys) sum += k.width;
        this.meanKeyWidth = this.keys.isEmpty() ? 1f : sum / this.keys.size();
    }

    public List<KeyInfo> getKeys() {
        return keys;
    }

    public float getMeanKeyWidth() {
        return meanKeyWidth;
    }

    public boolean isEmpty() {
        return keys.isEmpty();
    }

    public static KeyGeometry of(KeyInfo... infos) {
        List<KeyInfo> list = new ArrayList<>();
        Collections.addAll(list, infos);
        return new KeyGeometry(list);
    }

    public static String normalizeCodeString(String code) {
        return code == null ? "" : code.toLowerCase(Locale.US);
    }
}
