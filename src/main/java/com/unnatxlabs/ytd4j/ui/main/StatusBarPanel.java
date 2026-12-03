package com.unnatxlabs.ytd4j.ui.main;

import com.unnatxlabs.ytd4j.domain.event.BinariesStatusChangedEvent;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.model.AppMetadata;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Bottom status bar displaying live status messages, clickable binary engine readiness, and app version.
 */
public final class StatusBarPanel extends JPanel {

    private final JLabel statusLabel;
    private final JLabel engineStatusLabel;

    public StatusBarPanel(AppMetadata metadata, SwingEdtEventBridge eventBridge, Runnable onEngineStatusClick) {
        super(new MigLayout("insets 6 14 6 14, fillx", "[grow, fill]12[]12[]12[]", "[]"));
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UIManager.getColor("Component.borderColor")));

        this.statusLabel = new JLabel("Ready");
        this.engineStatusLabel = new JLabel("Engines: Checking...");
        this.engineStatusLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");
        this.engineStatusLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        this.engineStatusLabel.setToolTipText("Click to manage yt-dlp and ffmpeg binaries");
        this.engineStatusLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onEngineStatusClick.run();
            }
        });

        JLabel versionLabel = new JLabel("v" + metadata.version());
        versionLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        add(statusLabel, "growx");
        add(new JSeparator(SwingConstants.VERTICAL), "growy");
        add(engineStatusLabel);
        add(versionLabel);

        eventBridge.subscribe(StatusMessageEvent.class, this::onStatusMessage);
        eventBridge.subscribe(BinariesStatusChangedEvent.class, event -> onBinariesStatus(event.status()));
    }

    private void onStatusMessage(StatusMessageEvent event) {
        statusLabel.setText(event.message());
        String style = switch (event.level()) {
            case INFO -> "foreground: $Label.foreground";
            case SUCCESS -> "foreground: #2E9E5B";
            case WARNING -> "foreground: #D9822B";
            case ERROR -> "foreground: #D64545";
        };
        statusLabel.putClientProperty("FlatLaf.style", style);
    }

    private void onBinariesStatus(BinariesStatus status) {
        if (status.allReady()) {
            String ytVer = status.ytDlp().version().isBlank() ? "ready" : status.ytDlp().version();
            String ffVer = shortenVersion(status.ffmpeg().version());
            engineStatusLabel.setText("Engines: yt-dlp " + ytVer + " · ffmpeg " + ffVer);
            engineStatusLabel.putClientProperty("FlatLaf.style", "foreground: #2E9E5B");
        } else {
            engineStatusLabel.setText("Engines: Setup required (click to install)");
            engineStatusLabel.putClientProperty("FlatLaf.style", "foreground: #D9822B");
        }
    }

    private static String shortenVersion(String version) {
        if (version == null || version.isBlank()) {
            return "ready";
        }
        return version.length() > 14 ? version.substring(0, 14) : version;
    }
}
