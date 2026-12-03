package com.unnatxlabs.ytd4j.ui.settings;

import com.unnatxlabs.ytd4j.application.port.in.ManageBinariesUseCase;
import com.unnatxlabs.ytd4j.domain.event.BinariesStatusChangedEvent;
import com.unnatxlabs.ytd4j.domain.event.BinaryDownloadProgressEvent;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.BinaryDownloadProgress;
import com.unnatxlabs.ytd4j.domain.model.BinaryInfo;
import com.unnatxlabs.ytd4j.domain.model.BinaryTool;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSeparator;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Interactive modal for inspecting, auto-downloading, and updating managed yt-dlp and ffmpeg binaries.
 */
public final class BinarySetupDialog extends JDialog {

    private final ManageBinariesUseCase binariesUseCase;
    private final Map<BinaryTool, ToolCard> toolCards = new EnumMap<>(BinaryTool.class);
    private final JProgressBar progressBar;
    private final JLabel progressStageLabel;
    private final JButton installMissingButton;
    private final JButton recheckButton;
    private final JButton closeButton;
    private final List<AutoCloseable> subscriptions = new ArrayList<>();
    private boolean busy = false;

    public BinarySetupDialog(
            Frame owner,
            ManageBinariesUseCase binariesUseCase,
            SwingEdtEventBridge eventBridge
    ) {
        super(owner, "Manage yt-dlp & ffmpeg", true);
        this.binariesUseCase = Objects.requireNonNull(binariesUseCase, "binariesUseCase must not be null");
        Objects.requireNonNull(eventBridge, "eventBridge must not be null");

        setMinimumSize(new Dimension(620, 420));
        setResizable(false);

        JPanel root = new JPanel(new MigLayout("insets 20, wrap 1, fillx", "[grow, fill]", "[]4[]14[]10[]14[]8[]16[]"));

        JLabel title = new JLabel("Engine Binary Manager");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));

        JLabel subtitle = new JLabel(
                "YTD4j automatically downloads and manages yt-dlp and ffmpeg, or uses your custom / system PATH installations."
        );
        subtitle.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        ToolCard ytDlpCard = new ToolCard(BinaryTool.YT_DLP);
        ToolCard ffmpegCard = new ToolCard(BinaryTool.FFMPEG);
        toolCards.put(BinaryTool.YT_DLP, ytDlpCard);
        toolCards.put(BinaryTool.FFMPEG, ffmpegCard);

        this.progressStageLabel = new JLabel(" ");
        this.progressStageLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        this.progressBar = new JProgressBar(0, 100);
        this.progressBar.setStringPainted(true);
        this.progressBar.setVisible(false);

        this.recheckButton = new JButton("Re-check");
        this.recheckButton.addActionListener(e -> triggerRecheck());

        this.installMissingButton = new JButton("Install Missing");
        this.installMissingButton.putClientProperty("FlatLaf.styleClass", "default");
        this.installMissingButton.addActionListener(e -> triggerInstallMissing());

        this.closeButton = new JButton("Close");
        this.closeButton.addActionListener(e -> dispose());

        JPanel footer = new JPanel(new MigLayout("insets 0, fillx", "[]8[][grow, fill][]", "[]"));
        footer.add(recheckButton);
        footer.add(installMissingButton);
        footer.add(new JLabel(), "growx");
        footer.add(closeButton, "width 90!");

        root.add(title);
        root.add(subtitle, "growx");
        root.add(ytDlpCard, "growx");
        root.add(ffmpegCard, "growx");
        root.add(progressStageLabel, "growx");
        root.add(progressBar, "growx, hidemode 3");
        root.add(new JSeparator(), "growx");
        root.add(footer, "growx");

        setContentPane(root);

        subscriptions.add(eventBridge.subscribe(BinariesStatusChangedEvent.class, e -> applyStatus(e.status())));
        subscriptions.add(eventBridge.subscribe(BinaryDownloadProgressEvent.class, e -> applyProgress(e.progress())));

        applyStatus(binariesUseCase.getCachedStatus());
        triggerRecheck();

        pack();
        setLocationRelativeTo(owner);
    }

    @Override
    public void dispose() {
        for (AutoCloseable sub : subscriptions) {
            try {
                sub.close();
            } catch (Exception ignored) {
            }
        }
        subscriptions.clear();
        super.dispose();
    }

    private void triggerRecheck() {
        if (busy) {
            return;
        }
        setBusy(true, "Checking installed binaries...");
        binariesUseCase.refreshStatusAsync().whenComplete((status, err) -> SwingUtilities.invokeLater(() -> {
            setBusy(false, " ");
            if (err != null) {
                showError("Failed to inspect binaries", err);
            } else if (status != null) {
                applyStatus(status);
            }
        }));
    }

    private void triggerInstallMissing() {
        if (busy) {
            return;
        }
        setBusy(true, "Preparing download...");
        binariesUseCase.installMissingBinariesAsync().whenComplete((status, err) -> SwingUtilities.invokeLater(() -> {
            setBusy(false, err == null ? "Installation complete." : "Installation failed.");
            if (err != null) {
                showError("Failed to install binaries", err);
            } else if (status != null) {
                applyStatus(status);
            }
        }));
    }

    private void triggerInstallOrUpdate(BinaryTool tool) {
        if (busy) {
            return;
        }
        setBusy(true, "Preparing " + tool.executableBaseName() + " download...");
        binariesUseCase.installOrUpdateToolAsync(tool).whenComplete((info, err) -> SwingUtilities.invokeLater(() -> {
            setBusy(false, err == null ? tool.executableBaseName() + " is up to date." : "Update failed.");
            if (err != null) {
                showError("Failed to install " + tool.executableBaseName(), err);
            }
        }));
    }

    private void applyStatus(BinariesStatus status) {
        toolCards.get(BinaryTool.YT_DLP).update(status.ytDlp());
        toolCards.get(BinaryTool.FFMPEG).update(status.ffmpeg());
        installMissingButton.setEnabled(!busy && !status.allReady());
    }

    private void applyProgress(BinaryDownloadProgress progress) {
        progressStageLabel.setText(progress.stage());
        progressBar.setVisible(true);
        double pct = progress.percent();
        if (pct < 0) {
            progressBar.setIndeterminate(true);
            progressBar.setString(formatBytes(progress.bytesDownloaded()));
        } else {
            progressBar.setIndeterminate(false);
            progressBar.setValue((int) Math.round(pct));
            progressBar.setString(String.format("%.0f%% (%s / %s)",
                    pct, formatBytes(progress.bytesDownloaded()), formatBytes(progress.totalBytes())));
        }
    }

    private void setBusy(boolean isBusy, String stageText) {
        this.busy = isBusy;
        progressStageLabel.setText(stageText);
        progressBar.setVisible(isBusy);
        if (isBusy) {
            progressBar.setIndeterminate(true);
            progressBar.setString("Working...");
        }
        recheckButton.setEnabled(!isBusy);
        installMissingButton.setEnabled(!isBusy && !binariesUseCase.getCachedStatus().allReady());
        closeButton.setEnabled(!isBusy);
        toolCards.values().forEach(card -> card.setActionEnabled(!isBusy));
    }

    private void showError(String title, Throwable err) {
        Throwable root = (err.getCause() != null) ? err.getCause() : err;
        JOptionPane.showMessageDialog(
                this,
                root.getMessage() != null ? root.getMessage() : root.toString(),
                title,
                JOptionPane.ERROR_MESSAGE
        );
    }

    private static String formatBytes(long bytes) {
        if (bytes <= 0) {
            return "0 B";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return String.format("%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        return String.format("%.1f MB", mb);
    }

    private final class ToolCard extends JPanel {
        private final JLabel statusBadge;
        private final JLabel detailsLabel;
        private final JButton actionButton;

        ToolCard(BinaryTool tool) {
            super(new MigLayout("insets 14 16 14 16, fillx", "[grow, fill]12[]", "[]4[]"));
            putClientProperty("FlatLaf.style",
                    "arc: 12; border: 1,1,1,1,$Component.borderColor,1,12");

            JLabel nameLabel = new JLabel(tool.executableBaseName() + " — " + tool.description());
            nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, 13.5f));

            this.statusBadge = new JLabel("Checking...");
            this.statusBadge.setFont(statusBadge.getFont().deriveFont(Font.BOLD, 12f));

            this.detailsLabel = new JLabel(" ");
            this.detailsLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

            this.actionButton = new JButton("Install");
            this.actionButton.addActionListener(e -> triggerInstallOrUpdate(tool));

            JPanel titleRow = new JPanel(new MigLayout("insets 0", "[]10[]", "[]"));
            titleRow.setOpaque(false);
            titleRow.add(nameLabel);
            titleRow.add(statusBadge);

            add(titleRow, "cell 0 0");
            add(detailsLabel, "cell 0 1, growx");
            add(actionButton, "cell 1 0 1 2, aligny center, width 135!");
        }

        void update(BinaryInfo info) {
            if (info.isAvailable()) {
                statusBadge.setText("Ready (" + info.source().label() + ")");
                statusBadge.putClientProperty("FlatLaf.style", "foreground: #2E9E5B");
                String ver = info.version().isBlank() ? "detected" : "v" + info.version();
                detailsLabel.setText(ver + "  ·  " + info.executablePath());
                actionButton.setText(info.tool() == BinaryTool.YT_DLP ? "Update Latest" : "Reinstall");
            } else {
                statusBadge.setText("Not Installed");
                statusBadge.putClientProperty("FlatLaf.style", "foreground: #D9822B");
                detailsLabel.setText("Click Install to automatically download the latest official build.");
                actionButton.setText("Install");
            }
        }

        void setActionEnabled(boolean enabled) {
            actionButton.setEnabled(enabled);
        }
    }
}
