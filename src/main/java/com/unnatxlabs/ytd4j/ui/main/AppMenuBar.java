package com.unnatxlabs.ytd4j.ui.main;

import com.unnatxlabs.ytd4j.domain.event.ThemeChangedEvent;
import com.unnatxlabs.ytd4j.domain.model.AppTheme;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import com.unnatxlabs.ytd4j.ui.theme.ThemeManager;

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.util.EnumMap;
import java.util.Map;

/**
 * Application top menu bar with platform-appropriate shortcuts and live theme sync.
 */
public final class AppMenuBar extends JMenuBar {

    private final Map<AppTheme, JRadioButtonMenuItem> themeItems = new EnumMap<>(AppTheme.class);

    public AppMenuBar(
            ThemeManager themeManager,
            SwingEdtEventBridge eventBridge,
            Runnable onManageBinaries,
            Runnable onOpenSettings,
            Runnable onShowAbout,
            Runnable onExit
    ) {
        int menuMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        // File menu
        JMenu fileMenu = new JMenu("File");
        fileMenu.setMnemonic(KeyEvent.VK_F);

        JMenuItem settingsItem = new JMenuItem("Settings...");
        settingsItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, menuMask));
        settingsItem.addActionListener(e -> onOpenSettings.run());
        fileMenu.add(settingsItem);
        fileMenu.addSeparator();

        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, menuMask));
        exitItem.addActionListener(e -> onExit.run());
        fileMenu.add(exitItem);

        // View menu
        JMenu viewMenu = new JMenu("View");
        viewMenu.setMnemonic(KeyEvent.VK_V);

        JMenu themeMenu = new JMenu("Theme");
        ButtonGroup themeGroup = new ButtonGroup();
        for (AppTheme theme : AppTheme.values()) {
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(theme.displayName());
            item.setSelected(themeManager.currentTheme() == theme);
            item.addActionListener(e -> themeManager.applyTheme(theme));
            themeGroup.add(item);
            themeMenu.add(item);
            themeItems.put(theme, item);
        }
        viewMenu.add(themeMenu);

        // Tools menu
        JMenu toolsMenu = new JMenu("Tools");
        toolsMenu.setMnemonic(KeyEvent.VK_T);

        JMenuItem binariesItem = new JMenuItem("Manage yt-dlp & ffmpeg...");
        binariesItem.addActionListener(e -> onManageBinaries.run());
        toolsMenu.add(binariesItem);

        // Help menu
        JMenu helpMenu = new JMenu("Help");
        helpMenu.setMnemonic(KeyEvent.VK_H);

        JMenuItem aboutItem = new JMenuItem("About YTD4j");
        aboutItem.addActionListener(e -> onShowAbout.run());
        helpMenu.add(aboutItem);

        add(fileMenu);
        add(viewMenu);
        add(toolsMenu);
        add(helpMenu);

        eventBridge.subscribe(ThemeChangedEvent.class, event -> {
            JRadioButtonMenuItem item = themeItems.get(event.theme());
            if (item != null) {
                item.setSelected(true);
            }
        });
    }
}
