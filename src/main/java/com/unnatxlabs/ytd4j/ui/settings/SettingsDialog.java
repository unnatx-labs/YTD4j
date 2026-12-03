package com.unnatxlabs.ytd4j.ui.settings;

import com.unnatxlabs.ytd4j.application.port.in.ManageBinariesUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.AppTheme;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.io.File;
import java.util.Objects;

/**
 * Modal preferences dialog for download folder, theme, concurrency, metadata, subtitles, rate limit, and custom binaries.
 */
public final class SettingsDialog extends JDialog {

    private final ManageSettingsUseCase settingsUseCase;
    private final ManageBinariesUseCase binariesUseCase;

    private final JTextField downloadDirField;
    private final JComboBox<AppTheme> themeComboBox;
    private final JSpinner concurrencySpinner;
    private final JTextField filenameTemplateField;
    private final JCheckBox embedMetadataCheck;
    private final JCheckBox embedThumbnailCheck;
    private final JCheckBox downloadSubtitlesCheck;
    private final JTextField subtitleLanguagesField;
    private final JTextField rateLimitField;
    private final JTextField customYtDlpField;
    private final JTextField customFfmpegField;

    public SettingsDialog(
            Frame owner,
            ManageSettingsUseCase settingsUseCase,
            ManageBinariesUseCase binariesUseCase,
            Runnable onOpenBinaryManager
    ) {
        super(owner, "Settings", true);
        this.settingsUseCase = Objects.requireNonNull(settingsUseCase, "settingsUseCase must not be null");
        this.binariesUseCase = Objects.requireNonNull(binariesUseCase, "binariesUseCase must not be null");

        AppSettings current = settingsUseCase.getSettings();
        setMinimumSize(new Dimension(660, 560));
        setResizable(false);

        JPanel root = new JPanel(new MigLayout("insets 20, wrap 1, fillx", "[grow, fill]", "[]10[]12[]10[]12[]14[]"));

        // General Section
        JPanel generalPanel = new JPanel(new MigLayout("insets 0, fillx", "[155!, right]12[grow, fill]6[]", "[]8[]8[]"));
        this.downloadDirField = new JTextField(current.downloadDirectory());
        JButton browseDownloadBtn = new JButton("Browse...");
        browseDownloadBtn.addActionListener(e -> chooseDirectory(downloadDirField));

        this.themeComboBox = new JComboBox<>(AppTheme.values());
        this.themeComboBox.setSelectedItem(current.theme());

        this.concurrencySpinner = new JSpinner(new SpinnerNumberModel(
                current.maxConcurrentDownloads(),
                AppSettings.MIN_CONCURRENT_DOWNLOADS,
                AppSettings.MAX_CONCURRENT_DOWNLOADS,
                1
        ));

        generalPanel.add(new JLabel("Download folder:"));
        generalPanel.add(downloadDirField, "growx");
        generalPanel.add(browseDownloadBtn, "wrap");

        generalPanel.add(new JLabel("Theme:"));
        generalPanel.add(themeComboBox, "span 2, width 180!, wrap");

        generalPanel.add(new JLabel("Max concurrent jobs:"));
        generalPanel.add(concurrencySpinner, "span 2, width 80!");

        // Output & Subtitles Section
        JPanel outputPanel = new JPanel(new MigLayout("insets 0, fillx", "[155!, right]12[grow, fill]", "[]8[]8[]6[]6[]8[]"));
        this.filenameTemplateField = new JTextField(current.filenameTemplate());
        this.filenameTemplateField.setToolTipText(
                "yt-dlp output template, e.g. %(title)s [%(id)s].%(ext)s or %(uploader)s/%(title)s.%(ext)s"
        );
        this.rateLimitField = new JTextField(current.rateLimit());
        this.rateLimitField.putClientProperty("JTextField.placeholderText", "Unlimited (e.g. 5M or 500K)");

        this.embedMetadataCheck = new JCheckBox("Embed title, artist, and video metadata into output files", current.embedMetadata());
        this.embedThumbnailCheck = new JCheckBox("Embed video thumbnail as cover art (when supported)", current.embedThumbnail());
        this.downloadSubtitlesCheck = new JCheckBox("Download & embed subtitles (including auto-generated)", current.downloadSubtitles());

        this.subtitleLanguagesField = new JTextField(current.subtitleLanguages());
        this.subtitleLanguagesField.putClientProperty("JTextField.placeholderText", "e.g. en.*,hi");
        this.subtitleLanguagesField.setEnabled(current.downloadSubtitles());
        this.downloadSubtitlesCheck.addActionListener(e ->
                subtitleLanguagesField.setEnabled(downloadSubtitlesCheck.isSelected()));

        outputPanel.add(new JLabel("Filename template:"));
        outputPanel.add(filenameTemplateField, "growx, wrap");
        outputPanel.add(new JLabel("Speed limit:"));
        outputPanel.add(rateLimitField, "width 220!, wrap");
        outputPanel.add(new JLabel());
        outputPanel.add(embedMetadataCheck, "wrap");
        outputPanel.add(new JLabel());
        outputPanel.add(embedThumbnailCheck, "wrap");
        outputPanel.add(new JLabel());
        outputPanel.add(downloadSubtitlesCheck, "wrap");
        outputPanel.add(new JLabel("Subtitle languages:"));
        outputPanel.add(subtitleLanguagesField, "width 220!");

        // Binaries Override Section
        JPanel binariesPanel = new JPanel(new MigLayout("insets 0, fillx", "[155!, right]12[grow, fill]6[]4[]", "[]8[]8[]"));
        this.customYtDlpField = new JTextField(current.customYtDlpPath());
        this.customYtDlpField.putClientProperty("JTextField.placeholderText", "Auto-detect managed binary or system PATH");
        JButton browseYtDlpBtn = new JButton("Browse...");
        browseYtDlpBtn.addActionListener(e -> chooseExecutable(customYtDlpField, "Select yt-dlp executable"));
        JButton clearYtDlpBtn = new JButton("Clear");
        clearYtDlpBtn.addActionListener(e -> customYtDlpField.setText(""));

        this.customFfmpegField = new JTextField(current.customFfmpegPath());
        this.customFfmpegField.putClientProperty("JTextField.placeholderText", "Auto-detect managed binary or system PATH");
        JButton browseFfmpegBtn = new JButton("Browse...");
        browseFfmpegBtn.addActionListener(e -> chooseExecutable(customFfmpegField, "Select ffmpeg executable"));
        JButton clearFfmpegBtn = new JButton("Clear");
        clearFfmpegBtn.addActionListener(e -> customFfmpegField.setText(""));

        JButton manageBinariesBtn = new JButton("Open Managed Binary Setup...");
        manageBinariesBtn.addActionListener(e -> {
            dispose();
            onOpenBinaryManager.run();
        });

        binariesPanel.add(new JLabel("Custom yt-dlp path:"));
        binariesPanel.add(customYtDlpField, "growx");
        binariesPanel.add(browseYtDlpBtn);
        binariesPanel.add(clearYtDlpBtn, "wrap");

        binariesPanel.add(new JLabel("Custom ffmpeg path:"));
        binariesPanel.add(customFfmpegField, "growx");
        binariesPanel.add(browseFfmpegBtn);
        binariesPanel.add(clearFfmpegBtn, "wrap");

        binariesPanel.add(new JLabel());
        binariesPanel.add(manageBinariesBtn, "span 3");

        // Footer Buttons
        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        JButton saveButton = new JButton("Save Settings");
        saveButton.putClientProperty("FlatLaf.styleClass", "default");
        saveButton.addActionListener(e -> saveAndClose());
        getRootPane().setDefaultButton(saveButton);

        JPanel footer = new JPanel(new MigLayout("insets 0, fillx", "[grow, fill][]8[]", "[]"));
        footer.add(new JLabel(), "growx");
        footer.add(cancelButton, "width 95!");
        footer.add(saveButton, "width 125!");

        root.add(sectionHeader("General"), "growx");
        root.add(generalPanel, "growx");
        root.add(sectionHeader("Output, Subtitles & Rate Limit"), "growx");
        root.add(outputPanel, "growx");
        root.add(sectionHeader("CLI Binaries (Optional Overrides)"), "growx");
        root.add(binariesPanel, "growx");
        root.add(new JSeparator(), "growx");
        root.add(footer, "growx");

        setContentPane(root);
        pack();
        setLocationRelativeTo(owner);
    }

    private void saveAndClose() {
        String downloadDir = downloadDirField.getText().trim();
        if (downloadDir.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please choose a valid download directory.",
                    "Invalid Setting",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        AppSettings updated = new AppSettings(
                downloadDir,
                (AppTheme) themeComboBox.getSelectedItem(),
                ((Number) concurrencySpinner.getValue()).intValue(),
                filenameTemplateField.getText().trim(),
                embedMetadataCheck.isSelected(),
                embedThumbnailCheck.isSelected(),
                customYtDlpField.getText().trim(),
                customFfmpegField.getText().trim(),
                downloadSubtitlesCheck.isSelected(),
                subtitleLanguagesField.getText().trim(),
                rateLimitField.getText().trim()
        );

        settingsUseCase.updateSettings(updated);
        binariesUseCase.refreshStatusAsync();
        dispose();
    }

    private void chooseDirectory(JTextField target) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Default Download Directory");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (!target.getText().isBlank()) {
            File current = new File(target.getText().trim());
            if (current.exists()) {
                chooser.setCurrentDirectory(current);
            }
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void chooseExecutable(JTextField target, String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        if (!target.getText().isBlank()) {
            File current = new File(target.getText().trim());
            if (current.getParentFile() != null && current.getParentFile().exists()) {
                chooser.setCurrentDirectory(current.getParentFile());
            }
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private static JPanel sectionHeader(String title) {
        JPanel panel = new JPanel(new MigLayout("insets 0, fillx", "[]10[grow, fill]", "[]"));
        JLabel label = new JLabel(title);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 13f));
        panel.add(label);
        panel.add(new JSeparator(), "growx");
        return panel;
    }
}
