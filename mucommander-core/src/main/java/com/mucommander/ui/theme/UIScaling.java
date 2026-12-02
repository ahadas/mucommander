/*
 * This file is part of muCommander, http://www.mucommander.com
 *
 * muCommander is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 3 of the License, or
 * (at your option) any later version.
 *
 * muCommander is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.mucommander.ui.theme;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.util.UIScale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.UIManager;
import javax.swing.plaf.UIResource;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Toolkit;

/**
 * Determines the factor by which UI elements whose size is chosen by muCommander (theme fonts,
 * icons, explicit dimensions) should be scaled.
 * <p>
 * Two sources are combined:
 * <ul>
 * <li>FlatLaf's user scale factor, which honors {@code flatlaf.uiScale} and a custom default font.</li>
 * <li>The display scale reported by the desktop when the JVM does not scale window contents itself
 * (JEP 263, e.g. Retina or a DPI-aware JVM): on GNOME, the {@code gnome.Xft/DPI} desktop property.
 * Non-FlatLaf look &amp; feels such as Metal ignore this scale.</li>
 * </ul>
 * </p>
 *
 * @author Arik Hadas
 */
public final class UIScaling {
    private static final Logger LOGGER = LoggerFactory.getLogger(UIScaling.class);

    /** Cached display scale factor, -1 until computed. The display scale does not change during a session. */
    private static volatile float displayScaleFactor = -1;

    private UIScaling() {
    }

    /**
     * Returns the factor by which application-chosen sizes should be scaled.
     */
    public static float getScaleFactor() {
        return Math.max(UIScale.getUserScaleFactor(), getDisplayScaleFactor());
    }

    /**
     * Scales the given dimension by the factor returned by {@link #getScaleFactor()}.
     */
    public static int scale(int value) {
        return Math.round(value * getScaleFactor());
    }

    /**
     * Scales the given dimension by the factor returned by {@link #getScaleFactor()}.
     */
    public static float scale(float value) {
        return value * getScaleFactor();
    }

    /**
     * Scales the given dimension by the factor returned by {@link #getScaleFactor()}.
     */
    public static Dimension scale(Dimension dimension) {
        if (dimension == null)
            return null;
        return new Dimension(scale(dimension.width), scale(dimension.height));
    }

    /**
     * Scales the given insets by the factor returned by {@link #getScaleFactor()}.
     */
    public static Insets scale(Insets insets) {
        if (insets == null)
            return null;
        return new Insets(scale(insets.top), scale(insets.left), scale(insets.bottom), scale(insets.right));
    }

    /**
     * Scales a font so that it follows the UI scaling of the environment.
     * <p>
     * Fonts provided by FlatLaf's default values are {@link UIResource}s and are already scaled by
     * FlatLaf, so they are returned untouched to avoid scaling them twice. Non-FlatLaf look &amp;
     * feels, on the other hand, may not scale their fonts at all (e.g. Metal on GNOME with Xft DPI),
     * so their fonts are scaled as well.
     * </p>
     *
     * @param font font to scale, may be <code>null</code>
     * @return the scaled font, or the given font if it requires no scaling
     */
    public static Font scaleFont(Font font) {
        if (font == null)
            return null;

        float scaleFactor = getScaleFactor();
        if (scaleFactor == 1f)
            return font;

        if (font instanceof UIResource && UIManager.getLookAndFeel() instanceof FlatLaf) {
            LOGGER.trace("Font '{}' {}pt left unscaled: provided by FlatLaf's defaults", font.getFontName(), font.getSize());
            return font;
        }

        int scaledSize = Math.round(font.getSize() * scaleFactor);
        if (scaledSize == font.getSize())
            return font;

        LOGGER.trace("Font '{}' scaled from {}pt to {}pt (scale factor {})", font.getFontName(), font.getSize(), scaledSize, scaleFactor);
        return font.deriveFont((float) scaledSize);
    }

    /**
     * Returns the display scale factor that the JVM does not apply to window contents itself.
     * <p>
     * If AWT is already scaling windows, the factor is 1 because every component, fonts and icons
     * included, is scaled when painted - scaling them as well would scale them twice. Otherwise the
     * scale reported by the desktop is used: on GNOME, the {@code gnome.Xft/DPI} desktop property,
     * relative to 96 DPI.
     * </p>
     */
    public static float getDisplayScaleFactor() {
        if (displayScaleFactor >= 0)
            return displayScaleFactor;

        displayScaleFactor = computeDisplayScaleFactor();
        return displayScaleFactor;
    }

    private static float computeDisplayScaleFactor() {
        try {
            GraphicsConfiguration configuration = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice().getDefaultConfiguration();
            if (configuration.getDefaultTransform().getScaleX() > 1.0)
                // AWT already scales window contents, scaling sizes as well would scale them twice.
                return 1f;
        } catch (Exception e) {
            LOGGER.debug("Could not determine the AWT scale factor", e);
        }

        Object xftDpi = Toolkit.getDefaultToolkit().getDesktopProperty("gnome.Xft/DPI");
        if (xftDpi instanceof Integer) {
            int dpi = ((Integer) xftDpi) / 1024;
            if (dpi > 96)
                return dpi / 96f;
        }

        return 1f;
    }
}
