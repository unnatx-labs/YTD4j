package com.unnatxlabs.ytd4j.ui.download;

import com.unnatxlabs.ytd4j.application.port.in.DownloadQueueUseCase;
import com.unnatxlabs.ytd4j.domain.event.DownloadQueueChangedEvent;
import com.unnatxlabs.ytd4j.domain.event.DownloadTaskUpdatedEvent;
import com.unnatxlabs.ytd4j.domain.model.DownloadStatus;
import com.unnatxlabs.ytd4j.domain.model.DownloadTask;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Scrollable live download queue panel updating individual task cards smoothly on the Swing EDT.
 */
public final class DownloadQueuePanel extends JPanel {

    private final DownloadQueueUseCase queueUseCase;
    private final JLabel headerLabel;
    private final JButton clearFinishedButton;
    private final JButton cancelAllButton;
    private final JPanel cardsContainer;
    private final Map<String, DownloadItemCard> cardById = new LinkedHashMap<>();

    public DownloadQueuePanel(DownloadQueueUseCase queueUseCase, SwingEdtEventBridge eventBridge) {
        super(new MigLayout("insets 0 18 16 18, fill, wrap 1", "[grow, fill]", "[]8[grow, fill]"));
        this.queueUseCase = Objects.requireNonNull(queueUseCase, "queueUseCase must not be null");
        Objects.requireNonNull(eventBridge, "eventBridge must not be null");

        this.headerLabel = new JLabel("Download Queue");
        this.headerLabel.setFont(headerLabel.getFont().deriveFont(Font.BOLD, 14f));

        this.clearFinishedButton = new JButton("Clear Finished");
        this.clearFinishedButton.addActionListener(e -> queueUseCase.clearFinished());

        this.cancelAllButton = new JButton("Cancel All");
        this.cancelAllButton.addActionListener(e -> queueUseCase.cancelAllActive());

        JPanel toolbar = new JPanel(new MigLayout("insets 0, fillx", "[grow, fill][]8[]", "[]"));
        toolbar.add(headerLabel, "growx");
        toolbar.add(clearFinishedButton);
        toolbar.add(cancelAllButton);

        this.cardsContainer = new JPanel(new MigLayout("insets 8, fillx, wrap 1", "[grow, fill]", "[]"));
        JScrollPane scrollPane = new JScrollPane(cardsContainer);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(toolbar, "growx");
        add(scrollPane, "grow");

        eventBridge.subscribe(DownloadQueueChangedEvent.class, event -> rebuildQueue(event.tasks()));
        eventBridge.subscribe(DownloadTaskUpdatedEvent.class, event -> updateTaskCard(event.task()));

        rebuildQueue(queueUseCase.getTasks());
    }

    private void rebuildQueue(List<DownloadTask> tasks) {
        cardsContainer.removeAll();
        cardById.clear();

        if (tasks.isEmpty()) {
            JLabel emptyLabel = new JLabel("No downloads in queue yet. Fetch a video or playlist above to get started.");
            emptyLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");
            cardsContainer.add(emptyLabel, "alignx center, gaptop 24");
        } else {
            // Render newest tasks at top for immediate visibility
            for (int i = tasks.size() - 1; i >= 0; i--) {
                DownloadTask task = tasks.get(i);
                DownloadItemCard card = new DownloadItemCard(
                        task,
                        queueUseCase::cancelTask,
                        queueUseCase::retryTask,
                        queueUseCase::removeTask
                );
                cardById.put(task.id(), card);
                cardsContainer.add(card, "growx, gapbottom 6");
            }
        }

        refreshHeaderStats(tasks);
        cardsContainer.revalidate();
        cardsContainer.repaint();
    }

    private void updateTaskCard(DownloadTask task) {
        DownloadItemCard card = cardById.get(task.id());
        if (card == null) {
            rebuildQueue(queueUseCase.getTasks());
            return;
        }
        card.update(task);
        refreshHeaderStats(queueUseCase.getTasks());
    }

    private void refreshHeaderStats(List<DownloadTask> tasks) {
        long active = tasks.stream().filter(t -> t.status().isActive()).count();
        long queued = tasks.stream().filter(t -> t.status() == DownloadStatus.QUEUED).count();
        long finished = tasks.stream().filter(t -> t.status().isFinished()).count();

        if (tasks.isEmpty()) {
            headerLabel.setText("Download Queue");
        } else {
            headerLabel.setText(String.format(
                    "Download Queue (%d total · %d active · %d queued · %d finished)",
                    tasks.size(), active, queued, finished
            ));
        }

        clearFinishedButton.setEnabled(finished > 0);
        cancelAllButton.setEnabled(active > 0 || queued > 0);
    }
}
