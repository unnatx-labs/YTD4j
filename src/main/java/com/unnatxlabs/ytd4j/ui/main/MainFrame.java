package com.unnatxlabs.ytd4j.ui.main;

import com.unnatxlabs.ytd4j.application.port.in.DownloadQueueUseCase;
import com.unnatxlabs.ytd4j.application.port.in.GetAppMetadataUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageBinariesUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ProbeMediaUseCase;
import com.unnatxlabs.ytd4j.domain.event.ThemeChangedEvent;
import com.unnatxlabs.ytd4j.domain.model.AppMetadata;
import com.unnatxlabs.ytd4j.ui.common.AboutDialog;
import com.unnatxlabs.ytd4j.ui.download.DownloaderTabPanel;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import com.unnatxlabs.ytd4j.ui.settings.BinarySetupDialog;
import com.unnatxlabs.ytd4j.ui.settings.SettingsDialog;
import com.unnatxlabs.ytd4j.ui.theme.ThemeManager;
import net.miginfocom.swing.MigLayout;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.UIManager;
import java.awt.Dimension;
import java.awt.Font;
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
    private final ThemeManager themeManager;
    private final SwingEdtEventBridge eventBridge;
    private final JButton themeToggleButton;
    private Runnable onExitCallback = () -> {};

    public MainFrame(
            GetAppMetadataUseCase metadataUseCase,
            ManageSettingsUseCase settingsUseCase,
            ManageBinariesUseCase binariesUseCase,
            ProbeMediaUseCase probeMediaUseCase,
            DownloadQueueUseCase downloadQueueUseCase,
            ThemeManager themeManager,
            SwingEdtEventBridge eventBridge
    ) {
        this.metadata = Objects.requireNonNull(metadataUseCase, "metadataUseCase must not be null").getAppMetadata();
        this.settingsUseCase = Objects.requireNonNull(settingsUseCase, "settingsUseCase must not be null");
        this.binariesUseCase = Objects.requireNonNull(binariesUseCase, "binariesUseCase must not be null");
        this.probeMediaUseCase = Objects.requireNonNull(probeMediaUseCase, "probeMediaUseCase must not be null");
        this.downloadQueueUseCase = Objects.requireNonNull(downloadQueueUseCase, "downloadQueueUseCase must not be null");
        this.themeManager = Objects.requireNonNull(themeManager, "themeManager must not be null");
        this.eventBridge = Objects.requireNonNull(eventBridge, "eventBridge must not be null");

        setTitle(metadata.name() + " — YouTube Video & Playlist Downloader");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(920, 660));
        setPreferredSize(new Dimension(1080, 760));

        this.themeToggleButton = new JButton();
        updateThemeButtonText();
        this.themeToggleButton.addActionListener(e -> themeManager.toggleLightDark());

        eventBridge.subscribe(ThemeChangedEvent.class, e -> updateThemeButtonText());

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
        JPanel header = new JPanel(new MigLayout("insets 14 18 14 18, fillx", "[grow, fill][]8[]8[]", "[]2[]"));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Component.borderColor")));

        JLabel title = new JLabel(metadata.name());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 19f));

        JLabel subtitle = new JLabel("Clean, robust yt-dlp & ffmpeg desktop client by " + metadata.organization());
        subtitle.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        JButton binariesButton = new JButton("Binaries");
        binariesButton.addActionListener(e -> openBinarySetupDialog());

        JButton settingsButton = new JButton("Settings");
        settingsButton.addActionListener(e -> openSettingsDialog());

        header.add(title, "cell 0 0");
        header.add(subtitle, "cell 0 1");
        header.add(binariesButton, "cell 1 0 1 2, aligny center");
        header.add(settingsButton, "cell 2 0 1 2, aligny center");
        header.add(themeToggleButton, "cell 3 0 1 2, aligny center");
        return header;
    }

    private JTabbedPane buildWorkspaceTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.putClientProperty("JTabbedPane.tabType", "underlined");
        tabs.putClientProperty("JTabbedPane.tabHeight", 38);

        tabs.addTab("Downloader", new DownloaderTabPanel(
                probeMediaUseCase,
                downloadQueueUseCase,
                settingsUseCase,
                eventBridge
        ));

        tabs.addTab("History", buildEmptyStatePanel(
                "No Completed Downloads Yet",
                "Your completed video and audio downloads will appear here with quick actions to open files or re-download.",
                "History persistence will be added in Phase 5."
        ));

        return tabs;
    }

    private JPanel buildEmptyStatePanel(String heading, String description, String footnote) {
        JPanel wrapper = new JPanel(new MigLayout("insets 24, fill", "[grow, center]", "[grow, center]"));

        JPanel card = new JPanel(new MigLayout("insets 32 36 32 36, wrap 1, align center", "[center, 540!]", "[]10[]16[]"));
        card.putClientProperty("FlatLaf.style",
                "arc: 16; background: $Panel.background; border: 1,1,1,1,$Component.borderColor,1,16");

        JLabel titleLabel = new JLabel(heading);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 17f));

        JLabel descLabel = new JLabel("<html><div style='text-align: center;'>" + description + "</div></html>");
        descLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        JLabel footLabel = new JLabel("<html><div style='text-align: center;'>" + footnote + "</div></html>");
        footLabel.setFont(footLabel.getFont().deriveFont(Font.ITALIC, 12f));
        footLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        card.add(titleLabel);
        card.add(descLabel, "growx");
        card.add(footLabel, "growx");

        wrapper.add(card);
        return wrapper;
    }

    private void updateThemeButtonText() {
        themeToggleButton.setText(themeManager.isDarkActive() ? "Light Mode" : "Dark Mode");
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
        dispose();
        onExitCallback.run();
    }
}
