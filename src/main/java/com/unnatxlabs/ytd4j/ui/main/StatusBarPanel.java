package com.unnatxlabs.ytd4j.ui.main;

import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.model.AppMetadata;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

/**
 * Bottom status bar displaying live status messages, engine readiness, and build version.
 */
public final class StatusBarPanel extends JPanel {

    private final JLabel statusLabel;
    private final JLabel engineStatusLabel;

    public StatusBarPanel(AppMetadata metadata, SwingEdtEventBridge eventBridge) {
        super(new MigLayout("insets 6 14 6 14, fillx", "[grow, fill]12[]12[]12[]", "[]"));
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UIManager.getColor("Component.borderColor")));

        this.statusLabel = new JLabel("Ready");
        this.engineStatusLabel = new JLabel("Engines: Managed setup ready in Phase 2");
        this.engineStatusLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        JLabel versionLabel = new JLabel("v" + metadata.version());
        versionLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        add(statusLabel, "growx");
        add(new JSeparator(SwingConstants.VERTICAL), "growy");
        add(engineStatusLabel);
        add(versionLabel);

        eventBridge.subscribe(StatusMessageEvent.class, this::onStatusMessage);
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

    public void setEngineStatus(String status) {
        engineStatusLabel.setText(status);
    }
}
