package com.unnatxlabs.ytd4j;

import com.unnatxlabs.ytd4j.domain.model.AppTheme;
import com.unnatxlabs.ytd4j.infrastructure.config.AppConfig;
import com.unnatxlabs.ytd4j.infrastructure.config.AppPaths;
import com.unnatxlabs.ytd4j.ui.main.MainFrame;
import com.unnatxlabs.ytd4j.ui.theme.ThemeManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import javax.swing.SwingUtilities;

/**
 * Desktop entry point for YTD4j.
 * Configures OS-specific log paths and FlatLaf before booting Spring Context and launching MainFrame on the EDT.
 */
public final class Ytd4jApplication {

    private Ytd4jApplication() {
    }

    public static void main(String[] args) {
        configureSystemProperties();

        Logger log = LoggerFactory.getLogger(Ytd4jApplication.class);
        log.info("Starting YTD4j...");

        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class);
        context.registerShutdownHook();

        SwingUtilities.invokeLater(() -> {
            ThemeManager.initializeLookAndFeel(AppTheme.DARK);
            MainFrame mainFrame = context.getBean(MainFrame.class);
            mainFrame.setOnExitCallback(() -> {
                log.info("Shutting down YTD4j...");
                context.close();
            });
            mainFrame.setVisible(true);
            log.info("YTD4j UI launched successfully");
        });
    }

    private static void configureSystemProperties() {
        AppPaths paths = AppPaths.detect();
        System.setProperty("ytd4j.log.dir", paths.logsDir().toString());

        // Native macOS integration
        System.setProperty("apple.laf.useScreenMenuBar", "true");
        System.setProperty("apple.awt.application.name", "YTD4j");
        System.setProperty("apple.awt.application.appearance", "system");
    }
}
