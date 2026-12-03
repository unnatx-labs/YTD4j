package com.unnatxlabs.ytd4j.ui.download;

import com.unnatxlabs.ytd4j.domain.model.DownloadProgress;
import com.unnatxlabs.ytd4j.domain.model.DownloadStatus;
import com.unnatxlabs.ytd4j.domain.model.DownloadTask;
import net.miginfocom.swing.MigLayout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import java.awt.Desktop;
import java.awt.Font;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Live progress card representing a single download task in the queue.
 */
public final class DownloadItemCard extends JPanel {

    private static final Logger log = LoggerFactory.getLogger(DownloadItemCard.class);

    private final JLabel titleLabel;
    private final JLabel qualityLabel;
    private final JLabel statusBadge;
    private final JProgressBar progressBar;
    private final JLabel detailsLabel;
    private final JButton primaryActionButton;
    private final JButton removeButton;

    private final Consumer<String> onCancel;
    private final Consumer<String> onRetry;
    private final Consumer<String> onRemove;

    private DownloadTask currentTask;

    public DownloadItemCard(
            DownloadTask task,
            Consumer<String> onCancel,
            Consumer<String> onRetry,
            Consumer<String> onRemove
    ) {
        super(new MigLayout("insets 12 14 12 14, fillx", "[grow, fill]12[]6[]", "[]6[]4[]"));
        this.onCancel = Objects.requireNonNull(onCancel, "onCancel must not be null");
        this.onRetry = Objects.requireNonNull(onRetry, "onRetry must not be null");
        this.onRemove = Objects.requireNonNull(onRemove, "onRemove must not be null");

        putClientProperty("FlatLaf.style", "arc: 12; border: 1,1,1,1,$Component.borderColor,1,12");

        this.titleLabel = new JLabel();
        this.titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 13.5f));

        this.qualityLabel = new JLabel();
        this.qualityLabel.setFont(qualityLabel.getFont().deriveFont(11.5f));
        this.qualityLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        this.statusBadge = new JLabel();
        this.statusBadge.setFont(statusBadge.getFont().deriveFont(Font.BOLD, 12f));

        this.progressBar = new JProgressBar(0, 100);
        this.progressBar.setStringPainted(false);

        this.detailsLabel = new JLabel(" ");
        this.detailsLabel.setFont(detailsLabel.getFont().deriveFont(12f));
        this.detailsLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        this.primaryActionButton = new JButton();
        this.primaryActionButton.addActionListener(e -> handlePrimaryAction());

        this.removeButton = new JButton("Remove");
        this.removeButton.addActionListener(e -> {
            if (currentTask != null) {
                onRemove.accept(currentTask.id());
            }
        });

        JPanel headerRow = new JPanel(new MigLayout("insets 0, fillx", "[grow, fill]10[]10[]", "[]"));
        headerRow.setOpaque(false);
        headerRow.add(titleLabel, "growx");
        headerRow.add(qualityLabel);
        headerRow.add(statusBadge);

        add(headerRow, "cell 0 0, growx");
        add(progressBar, "cell 0 1, growx, height 10!");
        add(detailsLabel, "cell 0 2, growx");
        add(primaryActionButton, "cell 1 0 1 3, aligny center, width 105!");
        add(removeButton, "cell 2 0 1 3, aligny center, width 82!");

        update(task);
    }

    public void update(DownloadTask task) {
        this.currentTask = Objects.requireNonNull(task, "task must not be null");

        titleLabel.setText(task.selection().title());
        String quality = task.selection().usesCustomFormat()
                ? "Format " + task.selection().customFormatId()
                : task.selection().preset().displayName();
        qualityLabel.setText(quality);

        DownloadStatus status = task.status();
        statusBadge.setText(status.displayLabel());
        statusBadge.putClientProperty("FlatLaf.style", statusColorStyle(status));

        DownloadProgress progress = task.progress();
        if (status == DownloadStatus.COMPLETED) {
            progressBar.setIndeterminate(false);
            progressBar.setValue(100);
            Path out = task.outputFile() != null ? task.outputFile() : task.selection().outputDirectory();
            detailsLabel.setText("Saved to: " + out);
        } else if (status == DownloadStatus.FAILED) {
            progressBar.setIndeterminate(false);
            progressBar.setValue(0);
            detailsLabel.setText("Error: " + task.errorMessage());
            detailsLabel.setToolTipText(task.errorMessage());
        } else if (status == DownloadStatus.CANCELLED) {
            progressBar.setIndeterminate(false);
            detailsLabel.setText("Cancelled");
        } else if (status == DownloadStatus.QUEUED) {
            progressBar.setIndeterminate(false);
            progressBar.setValue(0);
            detailsLabel.setText("Waiting for available download slot...");
        } else {
            if (progress.isIndeterminate()) {
                progressBar.setIndeterminate(true);
            } else {
                progressBar.setIndeterminate(false);
                progressBar.setValue((int) Math.round(progress.percent()));
            }
            detailsLabel.setText(progress.formattedSummary());
        }

        switch (status) {
            case QUEUED, DOWNLOADING, POST_PROCESSING -> {
                primaryActionButton.setText("Cancel");
                primaryActionButton.setVisible(true);
                removeButton.setVisible(false);
            }
            case COMPLETED -> {
                primaryActionButton.setText("Open Folder");
                primaryActionButton.setVisible(true);
                removeButton.setVisible(true);
            }
            case FAILED, CANCELLED -> {
                primaryActionButton.setText("Retry");
                primaryActionButton.setVisible(true);
                removeButton.setVisible(true);
            }
        }
    }

    private void handlePrimaryAction() {
        if (currentTask == null) {
            return;
        }
        switch (currentTask.status()) {
            case QUEUED, DOWNLOADING, POST_PROCESSING -> onCancel.accept(currentTask.id());
            case FAILED, CANCELLED -> onRetry.accept(currentTask.id());
            case COMPLETED -> openOutputFolder(currentTask);
        }
    }

    private static void openOutputFolder(DownloadTask task) {
        Path target = task.outputFile();
        Path folder = (target != null && Files.isRegularFile(target))
                ? target.getParent()
                : task.selection().outputDirectory();
        if (folder == null || !Files.exists(folder)) {
            return;
        }
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            try {
                Desktop.getDesktop().open(new File(folder.toString()));
            } catch (Exception ex) {
                log.warn("Unable to open folder {}", folder, ex);
            }
        }
    }

    private static String statusColorStyle(DownloadStatus status) {
        return switch (status) {
            case QUEUED -> "foreground: $Label.disabledForeground";
            case DOWNLOADING -> "foreground: #3B82F6";
            case POST_PROCESSING -> "foreground: #A855F7";
            case COMPLETED -> "foreground: #2E9E5B";
            case FAILED -> "foreground: #D64545";
            case CANCELLED -> "foreground: #D9822B";
        };
    }
}
