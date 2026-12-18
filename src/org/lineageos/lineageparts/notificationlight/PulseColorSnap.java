/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.lineageparts.notificationlight;

final class PulseColorSnap {
    private static final int NO_CHOICE = -1;
    // Squared RGB distance. Keep the previous choice near a boundary during a drag.
    private static final int DRAG_MARGIN = 16;

    private int mChoice = NO_CHOICE;

    void reset() {
        mChoice = NO_CHOICE;
    }

    static boolean isEligible(int color) {
        int red = (color >>> 16) & 0xff;
        int green = (color >>> 8) & 0xff;
        int blue = color & 0xff;
        return red == 0 || green == 0 || blue == 0
                || red == green || red == blue || green == blue;
    }

    int snap(int color) {
        if (isEligible(color)) {
            reset();
            return color;
        }

        int[] rgb = {(color >>> 16) & 0xff, (color >>> 8) & 0xff, color & 0xff};
        int min = 0;
        int max = 0;
        for (int i = 1; i < rgb.length; i++) {
            if (rgb[i] < rgb[min]) {
                min = i;
            }
            if (rgb[i] > rgb[max]) {
                max = i;
            }
        }
        int mid = 3 - min - max;
        int low = rgb[min];
        int middle = rgb[mid];
        int high = rgb[max];
        int mergedLow = (low + middle + 1) / 2;

        // Keep the original maximum (the picker's vertical brightness coordinate).
        int[] distance = {
            square(low),                                      // Set the lowest channel to zero
            square(low - mergedLow) + square(middle - mergedLow),
            square(high - middle)
        };
        int best = 0;
        for (int i = 1; i < distance.length; i++) {
            if (distance[i] < distance[best]) {
                best = i;
            }
        }
        if (mChoice == NO_CHOICE || distance[mChoice] > distance[best] + DRAG_MARGIN) {
            mChoice = best;
        }

        switch (mChoice) {
            case 0:
                rgb[min] = 0;
                break;
            case 1:
                rgb[min] = mergedLow;
                rgb[mid] = mergedLow;
                break;
            case 2:
                rgb[mid] = high;
                break;
        }
        return (color & 0xff000000) | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2];
    }

    private static int square(int value) {
        return value * value;
    }
}
