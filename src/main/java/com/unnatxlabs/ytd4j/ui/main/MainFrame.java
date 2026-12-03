package com.unnatxlabs.ytd4j.ui.main;

import com.unnatxlabs.ytd4j.application.port.in.DownloadQueueUseCase;
import com.unnatxlabs.ytd4j.application.port.in.GetAppMetadataUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageBinariesUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageHistoryUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ProbeMediaUseCase;
import com.unnatxlabs.ytd4j.domain.event.ThemeChangedEvent;
import com.unnatxlabs.ytd4j.domain.model.AppMetadata;
import com.unnatxlabs.ytd4j.domain.model.DownloadStatus;
import com.unnatxlabs.ytd4j.ui.common.AboutDialog;
import com.unnatxlabs.ytd4j.ui.common.AppIcons;
import com.unnatxlabs.ytd4j.ui.download.DownloaderTabPanel;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import com.unnatxlabs.ytd4j.ui.history.HistoryPanel;
import com.unnatxlabs.ytd4j.ui.settings.BinarySetupDialog;
import com.unnatxlabs.ytd4j.ui.settings.SettingsDialog;
import com.unnatxlabs.ytd4j.ui.theme.ThemeManager;
import net.miginfocom.swing.MigLayout;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.UIManager;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Objects;

/**
 * Primary desktop window for YTD4j. Marked @Lazy so instantiation happens strictly on the Swing EDT.
 */
@Component
@Lazy
public final class MainFrame extends JFrame {

    private final AppMetadata metadata;
    private final ManageSettingsUseCase settingsUseCase;
    private final ManageBinariesUseCase binariesUseCase;
    private final ProbeMediaUseCase probeMediaUseCase;
    private final DownloadQueueUseCase downloadQueueUseCase;
    private final ManageHistoryUseCase historyUseCase;
    private final ThemeManager themeManager;
    private final SwingEdtEventBridge eventBridge;

    private final JButton themeToggleButton;
    private JTabbedPane workspaceTabs;
    private DownloaderTabPanel downloaderTabPanel;
    private Runnable onExitCallback = () -> {};

    public MainFrame(
            GetAppMetadataUseCase metadataUseCase,
            ManageSettingsUseCase settingsUseCase,
            ManageBinariesUseCase binariesUseCase,
            ProbeMediaUseCase probeMediaUseCase,
            DownloadQueueUseCase downloadQueueUseCase,
            ManageHistoryUseCase historyUseCase,
            ThemeManager themeManager,
            SwingEdtEventBridge eventBridge
    ) {
        this.metadata = Objects.requireNonNull(metadataUseCase, "metadataUseCase must not be null").getAppMetadata();
        this.settingsUseCase = Objects.requireNonNull(settingsUseCase, "settingsUseCase must not be null");
        this.binariesUseCase = Objects.requireNonNull(binariesUseCase, "binariesUseCase must not be null");
        this.probeMediaUseCase = Objects.requireNonNull(probeMediaUseCase, "probeMediaUseCase must not be null");
        this.downloadQueueUseCase = Objects.requireNonNull(downloadQueueUseCase, "downloadQueueUseCase must not be null");
        this.historyUseCase = Objects.requireNonNull(historyUseCase, "historyUseCase must not be null");
        this.themeManager = Objects.requireNonNull(themeManager, "themeManager must not be null");
        this.eventBridge = Objects.requireNonNull(eventBridge, "eventBridge must not be null");

        setTitle(metadata.name() + " — YouTube Video & Playlist Downloader");
        setIconImages(AppIcons.windowIcons());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(940, 680));
        setPreferredSize(new Dimension(1100, 780));

        this.themeToggleButton = new JButton();
        updateThemeButtonAppearance();
        this.themeToggleButton.addActionListener(e -> themeManager.toggleLightDark());

        eventBridge.subscribe(ThemeChangedEvent.class, e -> updateThemeButtonAppearance());

        setJMenuBar(new AppMenuBar(
                themeManager,
                eventBridge,
                this::openBinarySetupDialog,
                this::openSettingsDialog,
                this::showAboutDialog,
                this::requestExit
        ));

        JPanel root = new JPanel(new MigLayout("insets 0, fill, wrap 1", "[grow, fill]", "[]0[grow, fill]0[]"));
        root.add(buildHeaderPanel(), "growx");
        root.add(buildWorkspaceTabs(), "grow");
        root.add(new StatusBarPanel(metadata, eventBridge, this::openBinarySetupDialog), "growx");

        setContentPane(root);
        registerGlobalShortcuts();
        pack();
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                requestExit();
            }
        });

        // Probe yt-dlp & ffmpeg asynchronously without blocking startup
        binariesUseCase.refreshStatusAsync();
    }

    public void setOnExitCallback(Runnable onExitCallback) {
        this.onExitCallback = Objects.requireNonNull(onExitCallback, "onExitCallback must not be null");
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new MigLayout("insets 12 18 12 18, fillx", "[]12[grow, fill][]8[]8[]", "[]2[]"));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Component.borderColor")));

        JLabel logoLabel = new JLabel(AppIcons.appLogo(36));

        JLabel title = new JLabel(metadata.name());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 19f));

        JLabel subtitle = new JLabel("Clean, robust yt-dlp & ffmpeg desktop client by " + metadata.organization());
        subtitle.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        JButton binariesButton = new JButton("Binaries", AppIcons.themed("wrench", 15));
        binariesButton.addActionListener(e -> openBinarySetupDialog());

        JButton settingsButton = new JButton("Settings", AppIcons.themed("settings", 15));
        settingsButton.addActionListener(e -> openSettingsDialog());

        header.add(logoLabel, "cell 0 0 1 2, aligny center");
        header.add(title, "cell 1 0");
        header.add(subtitle, "cell 1 1");
        header.add(binariesButton, "cell 2 0 1 2, aligny center");
        header.add(settingsButton, "cell 3 0 1 2, aligny center");
        header.add(themeToggleButton, "cell 4 0 1 2, aligny center");
        return header;
    }

    private JTabbedPane buildWorkspaceTabs() {
        this.workspaceTabs = new JTabbedPane();
        workspaceTabs.putClientProperty("JTabbedPane.tabType", "underlined");
        workspaceTabs.putClientProperty("JTabbedPane.tabHeight", 38);

        this.downloaderTabPanel = new DownloaderTabPanel(
                probeMediaUseCase,
                downloadQueueUseCase,
                settingsUseCase,
                eventBridge,
                this::openBinarySetupDialog
        );

        HistoryPanel historyPanel = new HistoryPanel(
                historyUseCase,
                eventBridge,
                url -> {
                    workspaceTabs.setSelectedIndex(0);
                    downloaderTabPanel.loadAndProbeUrl(url);
                }
        );

        workspaceTabs.addTab("Downloader", AppIcons.themed("download", 15), downloaderTabPanel);
        workspaceTabs.addTab("History", AppIcons.themed("history", 15), historyPanel);

        return workspaceTabs;
    }

    private void registerGlobalShortcuts() {
        int menuMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        JComponent rootPane = getRootPane();

        bindShortcut(rootPane, "focusUrl", KeyStroke.getKeyStroke(KeyEvent.VK_L, menuMask), () -> {
            workspaceTabs.setSelectedIndex(0);
            downloaderTabPanel.focusUrlInput();
        });
        bindShortcut(rootPane, "pasteAndFetch",
                KeyStroke.getKeyStroke(KeyEvent.VK_V, menuMask | InputEvent.SHIFT_DOWN_MASK), () -> {
                    workspaceTabs.setSelectedIndex(0);
                    downloaderTabPanel.pasteAndFetch();
                });
        bindShortcut(rootPane, "tabDownloader", KeyStroke.getKeyStroke(KeyEvent.VK_1, menuMask),
                () -> workspaceTabs.setSelectedIndex(0));
        bindShortcut(rootPane, "tabHistory", KeyStroke.getKeyStroke(KeyEvent.VK_2, menuMask),
                () -> workspaceTabs.setSelectedIndex(1));
    }

    private static void bindShortcut(JComponent target, String actionKey, KeyStroke keyStroke, Runnable action) {
        target.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(keyStroke, actionKey);
        target.getActionMap().put(actionKey, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private void updateThemeButtonAppearance() {
        boolean dark = themeManager.isDarkActive();
        themeToggleButton.setText(dark ? "Light Mode" : "Dark Mode");
        themeToggleButton.setIcon(AppIcons.themed(dark ? "sun" : "moon", 15));
    }

    private void showAboutDialog() {
        new AboutDialog(this, metadata).setVisible(true);
    }

    private void openBinarySetupDialog() {
        new BinarySetupDialog(this, binariesUseCase, eventBridge).setVisible(true);
    }

    private void openSettingsDialog() {
        new SettingsDialog(this, settingsUseCase, binariesUseCase, this::openBinarySetupDialog).setVisible(true);
    }

    private void requestExit() {
        long activeCount = downloadQueueUseCase.getTasks().stream()
                .filter(task -> task.status() == DownloadStatus.DOWNLOADING
                        || task.status() == DownloadStatus.POST_PROCESSING
                        || task.status() == DownloadStatus.QUEUED)
                .count();
        if (activeCount > 0) {
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    activeCount + " download(s) are still queued or in progress.\n"
                            + "Exit YTD4j and cancel active downloads?",
                    "Confirm Exit",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        dispose();
        onExitCallback.run();
    }
}
