package com.unnatxlabs.ytd4j.ui.common;

import com.formdev.flatlaf.extras.FlatSVGIcon;

import javax.swing.Icon;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Image;
import java.util.List;

/**
 * Factory for crisp, HiDPI-ready, theme-aware FlatLaf SVG icons.
 */
public final class AppIcons {

    private static final Color SOURCE_STROKE = new Color(0x6E6E6E);

    private AppIcons() {
    }

    public static Icon themed(String name, int size) {
        FlatSVGIcon icon = new FlatSVGIcon("icons/" + name + ".svg", size, size);
        icon.setColorFilter(new FlatSVGIcon.ColorFilter(color -> {
            if (SOURCE_STROKE.equals(color)) {
                Color fg = UIManager.getColor("Label.foreground");
                return fg != null ? fg : color;
            }
            return color;
        }));
        return icon;
    }

    public static Icon appLogo(int size) {
        return new FlatSVGIcon("icons/app-logo.svg", size, size);
    }

    public static List<Image> windowIcons() {
        return List.of(
                new FlatSVGIcon("icons/app-logo.svg", 16, 16).getImage(),
                new FlatSVGIcon("icons/app-logo.svg", 32, 32).getImage(),
                new FlatSVGIcon("icons/app-logo.svg", 64, 64).getImage()
        );
    }
}
