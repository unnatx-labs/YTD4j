package com.unnatxlabs.ytd4j.ui.theme;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.extras.FlatAnimatedLafChange;
import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
import com.unnatxlabs.ytd4j.domain.event.ThemeChangedEvent;
import com.unnatxlabs.ytd4j.domain.model.AppTheme;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Insets;
import java.util.Objects;

/**
 * Manages FlatLaf initialization, global UI polish defaults, and persisted Light/Dark/System switching.
 */
@Component
public final class ThemeManager {

    private static final Logger log = LoggerFactory.getLogger(ThemeManager.class);

    private final ManageSettingsUseCase settingsUseCase;
    private volatile AppTheme appliedTheme;

    public ThemeManager(ManageSettingsUseCase settingsUseCase, SwingEdtEventBridge eventBridge) {
        this.settingsUseCase = Objects.requireNonNull(settingsUseCase, "settingsUseCase must not be null");
        Objects.requireNonNull(eventBridge, "eventBridge must not be null");
        this.appliedTheme = settingsUseCase.getSettings().theme();

        eventBridge.subscribe(ThemeChangedEvent.class, event -> applyLookAndFeelOnEdt(event.theme()));
    }

    /**
     * Initializes FlatLaf defaults prior to creating any Swing windows.
     */
    public static void initializeLookAndFeel(AppTheme initialTheme) {
        configureFlatLafDefaults();
        installTheme(initialTheme);
    }

    public AppTheme currentTheme() {
        return appliedTheme;
    }

    public void applyTheme(AppTheme theme) {
        Objects.requireNonNull(theme, "theme must not be null");
        applyLookAndFeelOnEdt(theme);
        settingsUseCase.updateTheme(theme);
    }

    public void toggleLightDark() {
        AppTheme next = isDarkActive() ? AppTheme.LIGHT : AppTheme.DARK;
        applyTheme(next);
    }

    public boolean isDarkActive() {
        return FlatLaf.isLafDark();
    }

    private void applyLookAndFeelOnEdt(AppTheme theme) {
        Runnable task = () -> {
            if (appliedTheme == theme && isMatchingLafInstalled(theme)) {
                return;
            }
            FlatAnimatedLafChange.showSnapshot();
            installTheme(theme);
            FlatLaf.updateUI();
            FlatAnimatedLafChange.hideSnapshotWithAnimation();

            appliedTheme = theme;
            log.info("Applied FlatLaf theme: {}", theme);
        };

        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    private static boolean isMatchingLafInstalled(AppTheme theme) {
        return switch (theme) {
            case LIGHT -> !FlatLaf.isLafDark();
            case DARK, SYSTEM -> FlatLaf.isLafDark();
        };
    }

    private static void configureFlatLafDefaults() {
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ProgressBar.arc", 10);
        UIManager.put("TabbedPane.tabArc", 8);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("TabbedPane.showTabSeparators", true);
    }

    private static void installTheme(AppTheme theme) {
        boolean installed = switch (theme) {
            case LIGHT -> FlatLightLaf.setup();
            case DARK, SYSTEM -> FlatDarkLaf.setup();
        };
        if (!installed) {
            log.warn("Failed to install FlatLaf theme {}", theme);
        }
    }
}
