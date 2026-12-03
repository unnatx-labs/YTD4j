package com.unnatxlabs.ytd4j;

import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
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
 * Configures OS-specific log paths and FlatLaf using persisted theme settings before launching MainFrame on the EDT.
 */
public final class Ytd4jApplication {

    private Ytd4jApplication() {
    }

    public static void main(String[] args) {
        configureSystemProperties();

        Logger log = LoggerFactory.getLogger(Ytd4jApplication.class);
        Thread.setDefaultUncaughtExceptionHandler((thread, ex) ->
                log.error("Uncaught exception on thread '{}'", thread.getName(), ex));
        log.info("Starting YTD4j...");

        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class);
        context.registerShutdownHook();

        AppTheme savedTheme = context.getBean(ManageSettingsUseCase.class).getSettings().theme();

        SwingUtilities.invokeLater(() -> {
            ThemeManager.initializeLookAndFeel(savedTheme);
            MainFrame mainFrame = context.getBean(MainFrame.class);
            mainFrame.setOnExitCallback(() -> {
                log.info("Shutting down YTD4j...");
                context.close();
            });
            mainFrame.setVisible(true);
            log.info("YTD4j UI launched successfully (theme={})", savedTheme);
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
