package com.unnatxlabs.ytd4j.ui.download;

import com.unnatxlabs.ytd4j.domain.model.DownloadSelection;
import com.unnatxlabs.ytd4j.domain.model.PlaylistEntry;
import com.unnatxlabs.ytd4j.domain.model.PlaylistInfo;
import com.unnatxlabs.ytd4j.domain.model.QualityPreset;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Interactive modal allowing multi-selection, live filtering, and range picking from a YouTube playlist.
 */
public final class PlaylistPickerDialog extends JDialog {

    private static final String[] CONTAINERS = {"Auto", "mp4", "mkv", "webm"};

    private final PlaylistTableModel tableModel;
    private final TableRowSorter<PlaylistTableModel> rowSorter;
    private final JComboBox<QualityPreset> presetCombo;
    private final JComboBox<String> containerCombo;
    private final JTextField outputDirField;
    private final JButton addButton;
    private List<DownloadSelection> confirmedSelections = List.of();

    public PlaylistPickerDialog(Window owner, PlaylistInfo playlist, String initialOutputDir) {
        super(owner, "Select Playlist Videos — " + playlist.title(), ModalityType.APPLICATION_MODAL);
        Objects.requireNonNull(playlist, "playlist must not be null");

        setMinimumSize(new Dimension(780, 560));
        setPreferredSize(new Dimension(860, 620));

        JPanel root = new JPanel(new MigLayout("insets 18, fill, wrap 1", "[grow, fill]", "[]4[]12[]10[grow, fill]12[]10[]10[]"));

        JLabel titleLabel = new JLabel(playlist.title());
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 17f));

        JLabel subtitleLabel = new JLabel(playlist.uploader() + "  ·  " + playlist.count() + " videos available");
        subtitleLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        // Filter & Range Toolbar
        JTextField searchField = new JTextField();
        searchField.putClientProperty("JTextField.placeholderText", "Filter by title or channel...");
        searchField.putClientProperty("JTextField.showClearButton", true);

        JTextField rangeField = new JTextField(14);
        rangeField.putClientProperty("JTextField.placeholderText", "Range e.g. 1-10, 15");
        rangeField.putClientProperty("JTextField.showClearButton", true);

        JButton applyRangeBtn = new JButton("Select Range");
        JButton selectAllBtn = new JButton("All");
        JButton selectNoneBtn = new JButton("None");

        JPanel toolbar = new JPanel(new MigLayout("insets 0, fillx", "[grow, fill]10[175!, fill]4[]8[]4[]", "[]"));
        toolbar.add(searchField, "growx");
        toolbar.add(rangeField, "growx");
        toolbar.add(applyRangeBtn);
        toolbar.add(selectAllBtn);
        toolbar.add(selectNoneBtn);

        // Entries Table
        this.tableModel = new PlaylistTableModel(playlist.entries());
        JTable table = new JTable(tableModel);
        table.setRowHeight(28);
        table.setShowHorizontalLines(true);
        table.getTableHeader().setReorderingAllowed(false);

        table.getColumnModel().getColumn(0).setMaxWidth(42);
        table.getColumnModel().getColumn(1).setMaxWidth(48);
        table.getColumnModel().getColumn(3).setPreferredWidth(160);
        table.getColumnModel().getColumn(3).setMaxWidth(220);
        table.getColumnModel().getColumn(4).setMaxWidth(85);

        this.rowSorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(rowSorter);

        // Format & Destination Row
        this.presetCombo = new JComboBox<>(QualityPreset.values());
        this.presetCombo.setSelectedItem(QualityPreset.BEST_VIDEO);
        this.containerCombo = new JComboBox<>(CONTAINERS);
        this.presetCombo.addActionListener(e -> syncContainerState());

        this.outputDirField = new JTextField(initialOutputDir);
        JButton browseBtn = new JButton("Browse...");
        browseBtn.addActionListener(e -> chooseOutputFolder());

        JPanel optionsPanel = new JPanel(new MigLayout("insets 0, fillx", "[]8[240!, fill]8[90!, fill]14[]8[grow, fill]6[]", "[]"));
        optionsPanel.add(new JLabel("Quality:"));
        optionsPanel.add(presetCombo, "growx");
        optionsPanel.add(containerCombo, "growx");
        optionsPanel.add(new JLabel("Folder:"));
        optionsPanel.add(outputDirField, "growx");
        optionsPanel.add(browseBtn);

        // Footer Buttons
        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        this.addButton = new JButton();
        this.addButton.putClientProperty("FlatLaf.styleClass", "default");
        this.addButton.addActionListener(e -> confirmAndClose());
        getRootPane().setDefaultButton(addButton);

        JPanel footer = new JPanel(new MigLayout("insets 0, fillx", "[grow, fill][]8[]", "[]"));
        footer.add(new JLabel(), "growx");
        footer.add(cancelButton, "width 95!");
        footer.add(addButton, "width 210!");

        // Wire listeners
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applySearchFilter(searchField.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applySearchFilter(searchField.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applySearchFilter(searchField.getText());
            }
        });

        selectAllBtn.addActionListener(e -> {
            tableModel.setAllSelected(true);
            updateAddButtonLabel();
        });
        selectNoneBtn.addActionListener(e -> {
            tableModel.setAllSelected(false);
            updateAddButtonLabel();
        });
        Runnable applyRange = () -> {
            Set<Integer> indices = parseRangeSpec(rangeField.getText(), playlist.count());
            if (!indices.isEmpty()) {
                tableModel.selectByIndices(indices);
                updateAddButtonLabel();
            }
        };
        applyRangeBtn.addActionListener(e -> applyRange.run());
        rangeField.addActionListener(e -> applyRange.run());
        tableModel.addTableModelListener(e -> updateAddButtonLabel());

        root.add(titleLabel, "growx");
        root.add(subtitleLabel, "growx");
        root.add(toolbar, "growx");
        root.add(new JScrollPane(table), "grow");
        root.add(optionsPanel, "growx");
        root.add(new JSeparator(), "growx");
        root.add(footer, "growx");

        setContentPane(root);
        syncContainerState();
        updateAddButtonLabel();
        pack();
        setLocationRelativeTo(owner);
    }

    public List<DownloadSelection> showAndCollectSelections() {
        setVisible(true);
        return confirmedSelections;
    }

    private void syncContainerState() {
        QualityPreset preset = (QualityPreset) presetCombo.getSelectedItem();
        containerCombo.setEnabled(preset == null || !preset.isAudioOnly());
    }

    private void applySearchFilter(String query) {
        if (query == null || query.isBlank()) {
            rowSorter.setRowFilter(null);
            return;
        }
        String needle = query.trim().toLowerCase();
        rowSorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends PlaylistTableModel, ? extends Integer> entry) {
                String title = String.valueOf(entry.getValue(2)).toLowerCase();
                String uploader = String.valueOf(entry.getValue(3)).toLowerCase();
                return title.contains(needle) || uploader.contains(needle);
            }
        });
    }

    private void updateAddButtonLabel() {
        int count = tableModel.selectedCount();
        addButton.setEnabled(count > 0);
        addButton.setText(count == 1 ? "Add 1 Video to Queue" : "Add " + count + " Videos to Queue");
    }

    private void confirmAndClose() {
        QualityPreset preset = (QualityPreset) presetCombo.getSelectedItem();
        String container = String.valueOf(containerCombo.getSelectedItem());
        if ("Auto".equalsIgnoreCase(container) || !containerCombo.isEnabled()) {
            container = "";
        }
        Path outputDir = Path.of(outputDirField.getText().trim());

        List<DownloadSelection> selections = new ArrayList<>();
        for (PlaylistEntry entry : tableModel.selectedEntries()) {
            selections.add(new DownloadSelection(
                    entry.title(),
                    entry.url(),
                    entry.thumbnailUrl(),
                    preset,
                    "",
                    container,
                    outputDir
            ));
        }
        this.confirmedSelections = List.copyOf(selections);
        dispose();
    }

    private void chooseOutputFolder() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Playlist Download Folder");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        File current = new File(outputDirField.getText().trim());
        if (current.exists()) {
            chooser.setCurrentDirectory(current);
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            outputDirField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    static Set<Integer> parseRangeSpec(String spec, int maxIndex) {
        Set<Integer> result = new HashSet<>();
        if (spec == null || spec.isBlank()) {
            return result;
        }
        for (String token : spec.split(",")) {
            String part = token.trim();
            if (part.isEmpty()) {
                continue;
            }
            if (part.contains("-")) {
                String[] bounds = part.split("-", 2);
                try {
                    int start = Math.max(1, Integer.parseInt(bounds[0].trim()));
                    int end = Math.min(maxIndex, Integer.parseInt(bounds[1].trim()));
                    for (int i = start; i <= end; i++) {
                        result.add(i);
                    }
                } catch (NumberFormatException ignored) {
                }
            } else {
                try {
                    int single = Integer.parseInt(part);
                    if (single >= 1 && single <= maxIndex) {
                        result.add(single);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return result;
    }

    private static final class PlaylistTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"", "#", "Title", "Channel", "Duration"};
        private final List<PlaylistEntry> entries;
        private final boolean[] selected;

        PlaylistTableModel(List<PlaylistEntry> entries) {
            this.entries = entries;
            this.selected = new boolean[entries.size()];
            for (int i = 0; i < selected.length; i++) {
                selected[i] = true;
            }
        }

        @Override
        public int getRowCount() {
            return entries.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 0 -> Boolean.class;
                case 1 -> Integer.class;
                default -> String.class;
            };
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 0;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            PlaylistEntry entry = entries.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> selected[rowIndex];
                case 1 -> entry.index();
                case 2 -> entry.title();
                case 3 -> entry.uploader();
                case 4 -> entry.formattedDuration();
                default -> "";
            };
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            if (columnIndex == 0 && aValue instanceof Boolean flag) {
                selected[rowIndex] = flag;
                fireTableCellUpdated(rowIndex, columnIndex);
            }
        }

        void setAllSelected(boolean flag) {
            for (int i = 0; i < selected.length; i++) {
                selected[i] = flag;
            }
            fireTableDataChanged();
        }

        void selectByIndices(Set<Integer> indices) {
            for (int i = 0; i < entries.size(); i++) {
                selected[i] = indices.contains(entries.get(i).index());
            }
            fireTableDataChanged();
        }

        int selectedCount() {
            int count = 0;
            for (boolean s : selected) {
                if (s) {
                    count++;
                }
            }
            return count;
        }

        List<PlaylistEntry> selectedEntries() {
            List<PlaylistEntry> out = new ArrayList<>();
            for (int i = 0; i < entries.size(); i++) {
                if (selected[i]) {
                    out.add(entries.get(i));
                }
            }
            return out;
        }
    }
}
