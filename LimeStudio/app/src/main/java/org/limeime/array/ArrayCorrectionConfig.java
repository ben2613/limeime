/*
 * Copyright 2026, The LimeIME Open Source Project — fork array code-correction
 */

package org.limeime.array;

import org.limeime.global.LIMEPreferenceManager;

/**
 * Tunable thresholds for {@link ArraySpatialCodeCorrector}, loaded from preferences when
 * {@code array_code_correction} is enabled.
 */
public final class ArrayCorrectionConfig {

    public final double bothLegalFlipMargin;
    public final double rescueFlipMargin;
    public final double verticalPreferenceFactor;
    public final double verticalBand;
    public final double trieContinueBonus;
    public final double trieExactBonus;

    public ArrayCorrectionConfig(double bothLegalFlipMargin, double rescueFlipMargin,
                                 double verticalPreferenceFactor, double verticalBand,
                                 double trieContinueBonus, double trieExactBonus) {
        this.bothLegalFlipMargin = bothLegalFlipMargin;
        this.rescueFlipMargin = rescueFlipMargin;
        this.verticalPreferenceFactor = verticalPreferenceFactor;
        this.verticalBand = verticalBand;
        this.trieContinueBonus = trieContinueBonus;
        this.trieExactBonus = trieExactBonus;
    }

    public static ArrayCorrectionConfig defaults() {
        return new ArrayCorrectionConfig(2.25, 0.85, 1.4, 0.28, 1.15, 0.55);
    }

    public static ArrayCorrectionConfig from(LIMEPreferenceManager pref) {
        if (pref == null) {
            return defaults();
        }
        ArrayCorrectionConfig d = defaults();
        return new ArrayCorrectionConfig(
                pref.getArrayCorrectionBothLegalMargin(),
                pref.getArrayCorrectionRescueMargin(),
                pref.getArrayCorrectionVerticalFactor(),
                pref.getArrayCorrectionVerticalBand(),
                d.trieContinueBonus,
                d.trieExactBonus);
    }
}