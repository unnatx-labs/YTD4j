package com.unnatxlabs.ytd4j.ui.history;

import com.unnatxlabs.ytd4j.application.port.in.ManageHistoryUseCase;
import com.unnatxlabs.ytd4j.domain.event.HistoryChangedEvent;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.model.DownloadHistoryItem;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import net.miginfocom.swing.MigLayout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Searchable table view of completed downloads with quick file, folder, clipboard, and re-download actions.
 */
public final class HistoryPanel extends JPanel {

    private static final Logger log = LoggerFactory.getLogger(HistoryPanel.class);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final ManageHistoryUseCase historyUseCase;
    private final SwingEdtEventBridge eventBridge;
    private final Consumer<String> onRedownloadUrl;

    private final HistoryTableModel tableModel;
    private final TableRowSorter<HistoryTableModel> rowSorter;
    private final JTable table;
    private final JLabel countLabel;
    private final JButton openFileBtn;
    private final JButton openFolderBtn;
    private final JButton copyUrlBtn;
    private final JButton redownloadBtn;
    private final JButton removeBtn;
    private final JButton clearAllBtn;

    public HistoryPanel(
            ManageHistoryUseCase historyUseCase,
            SwingEdtEventBridge eventBridge,
            Consumer<String> onRedownloadUrl
    ) {
        super(new MigLayout("insets 16 18 16 18, fill, wrap 1", "[grow, fill]", "[]10[grow, fill]10[]"));
        this.historyUseCase = Objects.requireNonNull(historyUseCase, "historyUseCase must not be null");
        this.eventBridge = Objects.requireNonNull(eventBridge, "eventBridge must not be null");
        this.onRedownloadUrl = Objects.requireNonNull(onRedownloadUrl, "onRedownloadUrl must not be null");

        this.countLabel = new JLabel("Completed Downloads");
        this.countLabel.setFont(countLabel.getFont().deriveFont(Font.BOLD, 14f));

        JTextField searchField = new JTextField();
        searchField.putClientProperty("JTextField.placeholderText", "Search history by title, quality, or file...");
        searchField.putClientProperty("JTextField.showClearButton", true);

        this.clearAllBtn = new JButton("Clear History");
        this.clearAllBtn.addActionListener(e -> confirmClearAll());

        JPanel topBar = new JPanel(new MigLayout("insets 0, fillx", "[]14[grow, fill]8[]", "[]"));
        topBar.add(countLabel);
        topBar.add(searchField, "growx");
        topBar.add(clearAllBtn);

        this.tableModel = new HistoryTableModel();
        this.table = new JTable(tableModel);
        this.table.setRowHeight(28);
        this.table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        this.table.setShowHorizontalLines(true);
        this.table.getTableHeader().setReorderingAllowed(false);

        this.table.getColumnModel().getColumn(0).setPreferredWidth(320);
        this.table.getColumnModel().getColumn(1).setPreferredWidth(170);
        this.table.getColumnModel().getColumn(2).setMaxWidth(95);
        this.table.getColumnModel().getColumn(3).setPreferredWidth(135);
        this.table.getColumnModel().getColumn(3).setMaxWidth(150);

        this.rowSorter = new TableRowSorter<>(tableModel);
        this.table.setRowSorter(rowSorter);

        this.table.getSelectionModel().addListSelectionListener(e -> syncActionStates());
        this.table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    openSelectedFile();
                }
            }
        });

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter(searchField.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter(searchField.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter(searchField.getText());
            }
        });

        // Bottom actions bar
        this.openFileBtn = new JButton("Open File");
        this.openFileBtn.addActionListener(e -> openSelectedFile());

        this.openFolderBtn = new JButton("Open Folder");
        this.openFolderBtn.addActionListener(e -> openSelectedFolder());

        this.copyUrlBtn = new JButton("Copy URL");
        this.copyUrlBtn.addActionListener(e -> copySelectedUrl());

        this.redownloadBtn = new JButton("Re-download");
        this.redownloadBtn.addActionListener(e -> redownloadSelected());

        this.removeBtn = new JButton("Remove");
        this.removeBtn.addActionListener(e -> removeSelected());

        JPanel actionBar = new JPanel(new MigLayout("insets 0, fillx", "[]6[]6[]6[][grow, fill][]", "[]"));
        actionBar.add(openFileBtn);
        actionBar.add(openFolderBtn);
        actionBar.add(copyUrlBtn);
        actionBar.add(redownloadBtn);
        actionBar.add(new JLabel(), "growx");
        actionBar.add(removeBtn);

        add(topBar, "growx");
        add(new JScrollPane(table), "grow");
        add(actionBar, "growx");

        eventBridge.subscribe(HistoryChangedEvent.class, event -> refreshItems(event.items()));
        refreshItems(historyUseCase.getHistory());
    }

    private void refreshItems(List<DownloadHistoryItem> items) {
        tableModel.setItems(items);
        countLabel.setText("Completed Downloads (" + items.size() + ")");
        clearAllBtn.setEnabled(!items.isEmpty());
        syncActionStates();
    }

    private void syncActionStates() {
        boolean hasSelection = getSelectedItem() != null;
        openFileBtn.setEnabled(hasSelection);
        openFolderBtn.setEnabled(hasSelection);
        copyUrlBtn.setEnabled(hasSelection);
        redownloadBtn.setEnabled(hasSelection);
        removeBtn.setEnabled(hasSelection);
    }

    private DownloadHistoryItem getSelectedItem() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return tableModel.getItemAt(modelRow);
    }

    private void applyFilter(String query) {
        if (query == null || query.isBlank()) {
            rowSorter.setRowFilter(null);
            return;
        }
        String needle = query.trim().toLowerCase();
        rowSorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends HistoryTableModel, ? extends Integer> entry) {
                for (int col = 0; col < entry.getValueCount(); col++) {
                    if (String.valueOf(entry.getValue(col)).toLowerCase().contains(needle)) {
                        return true;
                    }
                }
                return false;
            }
        });
    }

    private void openSelectedFile() {
        DownloadHistoryItem item = getSelectedItem();
        if (item == null || item.outputFilePath().isBlank()) {
            return;
        }
        Path file = Path.of(item.outputFilePath());
        if (!Files.exists(file)) {
            JOptionPane.showMessageDialog(
                    this,
                    "File no longer exists at:\n" + file,
                    "File Not Found",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        openDesktopPath(file);
    }

    private void openSelectedFolder() {
        DownloadHistoryItem item = getSelectedItem();
        if (item == null || item.outputFilePath().isBlank()) {
            return;
        }
        Path path = Path.of(item.outputFilePath());
        Path folder = Files.isDirectory(path) ? path : path.getParent();
        if (folder != null && Files.exists(folder)) {
            openDesktopPath(folder);
        }
    }

    private void copySelectedUrl() {
        DownloadHistoryItem item = getSelectedItem();
        if (item == null || item.url().isBlank()) {
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(item.url()), null);
        eventBridge.dispatch(StatusMessageEvent.info("Copied URL to clipboard"));
    }

    private void redownloadSelected() {
        DownloadHistoryItem item = getSelectedItem();
        if (item != null && !item.url().isBlank()) {
            onRedownloadUrl.accept(item.url());
        }
    }

    private void removeSelected() {
        DownloadHistoryItem item = getSelectedItem();
        if (item != null) {
            historyUseCase.removeEntry(item.id());
        }
    }

    private void confirmClearAll() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Clear all completed download history entries? (Downloaded files on disk will NOT be deleted.)",
                "Clear History",
                JOptionPane.YES_NO_OPTION
        );
        if (choice == JOptionPane.YES_OPTION) {
            historyUseCase.clearHistory();
        }
    }

    private static void openDesktopPath(Path target) {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            try {
                Desktop.getDesktop().open(new File(target.toString()));
            } catch (Exception ex) {
                log.warn("Unable to open path {}", target, ex);
            }
        }
    }

    private static final class HistoryTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Title", "Quality", "Size", "Completed", "Output Path"};
        private final List<DownloadHistoryItem> rows = new ArrayList<>();

        void setItems(List<DownloadHistoryItem> items) {
            rows.clear();
            rows.addAll(items);
            fireTableDataChanged();
        }

        DownloadHistoryItem getItemAt(int row) {
            return rows.get(row);
        }

        @Override
        public int getRowCount() {
            return rows.size();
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
        public Object getValueAt(int rowIndex, int columnIndex) {
            DownloadHistoryItem item = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> item.title();
                case 1 -> item.qualityLabel();
                case 2 -> item.formattedSize();
                case 3 -> DATE_FORMAT.format(item.completedAt());
                case 4 -> item.outputFilePath();
                default -> "";
            };
        }
    }
}
