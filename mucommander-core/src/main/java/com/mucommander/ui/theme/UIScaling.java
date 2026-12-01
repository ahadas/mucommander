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

import com.formdev.flatlaf.util.UIScale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;

/**
 * Determines the factor by which UI elements whose size is chosen by muCommander (theme fonts,
 * file icons) should be scaled.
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

    private UIScaling() {
    }

    /**
     * Returns the factor by which application-chosen sizes should be scaled.
     */
    public static float getScaleFactor() {
        return Math.max(UIScale.getUserScaleFactor(), getDisplayScaleFactor());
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
