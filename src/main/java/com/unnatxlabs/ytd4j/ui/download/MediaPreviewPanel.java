package com.unnatxlabs.ytd4j.ui.download;

import com.unnatxlabs.ytd4j.domain.model.DownloadSelection;
import com.unnatxlabs.ytd4j.domain.model.MediaItem;
import com.unnatxlabs.ytd4j.domain.model.QualityPreset;
import com.unnatxlabs.ytd4j.domain.model.VideoFormat;
import net.miginfocom.swing.MigLayout;

import javax.imageio.ImageIO;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URI;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Displays probed single-video metadata, async thumbnail preview, quality presets, and exact format picker.
 */
public final class MediaPreviewPanel extends JPanel {

    private static final int THUMB_WIDTH = 256;
    private static final int THUMB_HEIGHT = 144;
    private static final String[] CONTAINERS = {"Auto", "mp4", "mkv", "webm"};

    private final JLabel thumbnailLabel;
    private final JLabel titleLabel;
    private final JLabel metaLabel;
    private final JLabel resolutionsLabel;
    private final JComboBox<QualityPreset> presetCombo;
    private final JComboBox<String> containerCombo;
    private final JCheckBox exactFormatCheck;
    private final JComboBox<VideoFormat> exactFormatCombo;
    private final JTextField outputDirField;
    private final JButton addButton;

    private final Consumer<DownloadSelection> onAddSelection;
    private final AtomicLong thumbnailLoadToken = new AtomicLong(0);
    private MediaItem currentItem;

    public MediaPreviewPanel(String initialOutputDir, Consumer<DownloadSelection> onAddSelection) {
        super(new MigLayout("insets 16 18 16 18, fillx", "[256!]18[grow, fill]", "[]"));
        this.onAddSelection = Objects.requireNonNull(onAddSelection, "onAddSelection must not be null");
        putClientProperty("FlatLaf.style", "arc: 14; border: 1,1,1,1,$Component.borderColor,1,14");

        this.thumbnailLabel = new JLabel("No Preview", SwingConstants.CENTER);
        this.thumbnailLabel.setPreferredSize(new Dimension(THUMB_WIDTH, THUMB_HEIGHT));
        this.thumbnailLabel.setMinimumSize(new Dimension(THUMB_WIDTH, THUMB_HEIGHT));
        this.thumbnailLabel.putClientProperty("FlatLaf.style",
                "arc: 10; border: 1,1,1,1,$Component.borderColor,1,10; foreground: $Label.disabledForeground");

        this.titleLabel = new JLabel(" ");
        this.titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 16f));

        this.metaLabel = new JLabel(" ");
        this.metaLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        this.resolutionsLabel = new JLabel(" ");
        this.resolutionsLabel.setFont(resolutionsLabel.getFont().deriveFont(12f));
        this.resolutionsLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        this.presetCombo = new JComboBox<>(QualityPreset.values());
        this.presetCombo.setSelectedItem(QualityPreset.BEST_VIDEO);
        this.presetCombo.addActionListener(e -> syncControlStates());

        this.containerCombo = new JComboBox<>(CONTAINERS);

        this.exactFormatCheck = new JCheckBox("Exact format:");
        this.exactFormatCheck.addActionListener(e -> syncControlStates());

        this.exactFormatCombo = new JComboBox<>();
        this.exactFormatCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus
            ) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof VideoFormat fmt) {
                    setText(fmt.displayLabel());
                }
                return this;
            }
        });
        this.exactFormatCombo.setEnabled(false);

        this.outputDirField = new JTextField(initialOutputDir);
        JButton browseBtn = new JButton("Browse...");
        browseBtn.addActionListener(e -> chooseOutputFolder());

        this.addButton = new JButton("Add to Download Queue");
        this.addButton.putClientProperty("FlatLaf.styleClass", "default");
        this.addButton.addActionListener(e -> emitSelection());

        JPanel rightCol = new JPanel(new MigLayout(
                "insets 0, fillx",
                "[100!, right]8[grow, fill]8[]",
                "[]4[]4[]12[]8[]8[]12[]"
        ));
        rightCol.setOpaque(false);

        rightCol.add(titleLabel, "span 3, growx, wrap");
        rightCol.add(metaLabel, "span 3, growx, wrap");
        rightCol.add(resolutionsLabel, "span 3, growx, wrap");

        rightCol.add(new JLabel("Quality:"));
        rightCol.add(presetCombo, "growx");
        rightCol.add(containerCombo, "width 95!, wrap");

        rightCol.add(exactFormatCheck, "alignx right");
        rightCol.add(exactFormatCombo, "span 2, growx, wrap");

        rightCol.add(new JLabel("Save to:"));
        rightCol.add(outputDirField, "growx");
        rightCol.add(browseBtn, "width 95!, wrap");

        rightCol.add(addButton, "span 3, alignx right, height 34!, width 200!");

        add(thumbnailLabel, "aligny top");
        add(rightCol, "growx");

        syncControlStates();
    }

    public void setDefaultOutputDirectory(String outputDir) {
        if (outputDir != null && !outputDir.isBlank()) {
            outputDirField.setText(outputDir);
        }
    }

    public void displayItem(MediaItem item) {
        this.currentItem = Objects.requireNonNull(item, "item must not be null");

        titleLabel.setText("<html><body style='width: 460px'>" + escapeHtml(item.title()) + "</body></html>");

        StringBuilder meta = new StringBuilder();
        meta.append(item.uploader()).append("  ·  ").append(item.formattedDuration());
        if (item.viewCount() >= 0) {
            meta.append("  ·  ").append(NumberFormat.getIntegerInstance().format(item.viewCount())).append(" views");
        }
        metaLabel.setText(meta.toString());

        List<Integer> heights = item.availableHeights();
        if (!heights.isEmpty()) {
            String resList = heights.stream().limit(6).map(h -> h + "p").collect(Collectors.joining(", "));
            resolutionsLabel.setText("Available resolutions: " + resList + "  (" + item.formats().size() + " streams)");
        } else {
            resolutionsLabel.setText(item.formats().size() + " streams available");
        }

        DefaultComboBoxModel<VideoFormat> formatModel = new DefaultComboBoxModel<>();
        item.videoFormats().forEach(formatModel::addElement);
        item.audioFormats().forEach(formatModel::addElement);
        exactFormatCombo.setModel(formatModel);
        exactFormatCheck.setSelected(false);
        exactFormatCheck.setEnabled(formatModel.getSize() > 0);
        syncControlStates();

        loadThumbnailAsync(item.thumbnailUrl());
    }

    private void syncControlStates() {
        boolean exact = exactFormatCheck.isSelected() && exactFormatCombo.getItemCount() > 0;
        presetCombo.setEnabled(!exact);
        exactFormatCombo.setEnabled(exact);

        QualityPreset selectedPreset = (QualityPreset) presetCombo.getSelectedItem();
        boolean audioPreset = !exact && selectedPreset != null && selectedPreset.isAudioOnly();
        containerCombo.setEnabled(!audioPreset);
    }

    private void emitSelection() {
        if (currentItem == null) {
            return;
        }
        QualityPreset preset = (QualityPreset) presetCombo.getSelectedItem();
        String customFormatId = "";
        if (exactFormatCheck.isSelected() && exactFormatCombo.getSelectedItem() instanceof VideoFormat fmt) {
            customFormatId = fmt.isVideoOnly() ? fmt.formatId() + "+bestaudio/best" : fmt.formatId();
        }
        String container = String.valueOf(containerCombo.getSelectedItem());
        if ("Auto".equalsIgnoreCase(container) || !containerCombo.isEnabled()) {
            container = "";
        }
        Path outputDir = Path.of(outputDirField.getText().trim());

        onAddSelection.accept(new DownloadSelection(
                currentItem.title(),
                currentItem.webpageUrl(),
                currentItem.thumbnailUrl(),
                preset,
                customFormatId,
                container,
                outputDir
        ));
    }

    private void loadThumbnailAsync(String thumbnailUrl) {
        long token = thumbnailLoadToken.incrementAndGet();
        thumbnailLabel.setIcon(null);
        thumbnailLabel.setText(thumbnailUrl.isBlank() ? "No Preview" : "Loading preview...");
        if (thumbnailUrl.isBlank()) {
            return;
        }

        Thread.ofVirtual().start(() -> {
            try {
                BufferedImage img = ImageIO.read(URI.create(thumbnailUrl).toURL());
                if (img == null) {
                    return;
                }
                BufferedImage scaled = scaleToCover(img, THUMB_WIDTH, THUMB_HEIGHT);
                SwingUtilities.invokeLater(() -> {
                    if (thumbnailLoadToken.get() == token) {
                        thumbnailLabel.setText(null);
                        thumbnailLabel.setIcon(new ImageIcon(scaled));
                    }
                });
            } catch (Exception ignored) {
                SwingUtilities.invokeLater(() -> {
                    if (thumbnailLoadToken.get() == token) {
                        thumbnailLabel.setText("Preview unavailable");
                    }
                });
            }
        });
    }

    private static BufferedImage scaleToCover(BufferedImage source, int targetW, int targetH) {
        double scale = Math.min((double) targetW / source.getWidth(), (double) targetH / source.getHeight());
        int w = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(source.getHeight() * scale));

        BufferedImage output = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = output.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(source, 0, 0, w, h, null);
        g.dispose();
        return output;
    }

    private void chooseOutputFolder() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Download Folder");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        File current = new File(outputDirField.getText().trim());
        if (current.exists()) {
            chooser.setCurrentDirectory(current);
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            outputDirField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
