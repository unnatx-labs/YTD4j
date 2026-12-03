package com.unnatxlabs.ytd4j.ui.download;

import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ProbeMediaUseCase;
import com.unnatxlabs.ytd4j.domain.event.SettingsUpdatedEvent;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.model.DownloadSelection;
import com.unnatxlabs.ytd4j.domain.model.MediaProbeResult;
import com.unnatxlabs.ytd4j.domain.model.PlaylistInfo;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import net.miginfocom.swing.MigLayout;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.CardLayout;
import java.awt.Font;
import java.awt.Window;
import java.util.List;
import java.util.Objects;

/**
 * Main Downloader workspace combining URL probing, Single-Video preview, Playlist picker, and staged queue preview.
 */
public final class DownloaderTabPanel extends JPanel {

    private static final String CARD_EMPTY = "EMPTY";
    private static final String CARD_LOADING = "LOADING";
    private static final String CARD_VIDEO = "VIDEO";
    private static final String CARD_PLAYLIST = "PLAYLIST";

    private final ProbeMediaUseCase probeMediaUseCase;
    private final ManageSettingsUseCase settingsUseCase;
    private final SwingEdtEventBridge eventBridge;

    private final UrlInputPanel urlInputPanel;
    private final CardLayout previewCards;
    private final JPanel previewContainer;
    private final MediaPreviewPanel videoPreviewPanel;
    private final JLabel playlistTitleLabel;
    private final JLabel playlistMetaLabel;
    private PlaylistInfo currentPlaylist;

    private final DefaultListModel<String> stagedQueueModel = new DefaultListModel<>();
    private final JLabel queueHeaderLabel;

    public DownloaderTabPanel(
            ProbeMediaUseCase probeMediaUseCase,
            ManageSettingsUseCase settingsUseCase,
            SwingEdtEventBridge eventBridge
    ) {
        super(new MigLayout("insets 0, fill, wrap 1", "[grow, fill]", "[]4[]12[grow, fill]"));
        this.probeMediaUseCase = Objects.requireNonNull(probeMediaUseCase, "probeMediaUseCase must not be null");
        this.settingsUseCase = Objects.requireNonNull(settingsUseCase, "settingsUseCase must not be null");
        this.eventBridge = Objects.requireNonNull(eventBridge, "eventBridge must not be null");

        this.urlInputPanel = new UrlInputPanel(this::handleProbeRequest);

        this.previewCards = new CardLayout();
        this.previewContainer = new JPanel(previewCards);

        this.videoPreviewPanel = new MediaPreviewPanel(
                settingsUseCase.getSettings().downloadDirectory(),
                selection -> enqueueSelections(List.of(selection))
        );

        this.playlistTitleLabel = new JLabel(" ");
        this.playlistTitleLabel.setFont(playlistTitleLabel.getFont().deriveFont(Font.BOLD, 16f));
        this.playlistMetaLabel = new JLabel(" ");
        this.playlistMetaLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        previewContainer.add(buildEmptyCard(), CARD_EMPTY);
        previewContainer.add(buildLoadingCard(), CARD_LOADING);
        previewContainer.add(wrapCard(videoPreviewPanel), CARD_VIDEO);
        previewContainer.add(buildPlaylistSummaryCard(), CARD_PLAYLIST);
        previewCards.show(previewContainer, CARD_EMPTY);

        // Staged queue area (upgraded to full live concurrent engine in Phase 4)
        this.queueHeaderLabel = new JLabel("Download Queue (0)");
        this.queueHeaderLabel.setFont(queueHeaderLabel.getFont().deriveFont(Font.BOLD, 14f));

        JList<String> queueList = new JList<>(stagedQueueModel);
        queueList.setFixedCellHeight(30);

        JPanel queueSection = new JPanel(new MigLayout("insets 0 18 16 18, fill, wrap 1", "[grow, fill]", "[]8[grow, fill]"));
        queueSection.add(queueHeaderLabel, "growx");
        queueSection.add(new JScrollPane(queueList), "grow");

        add(urlInputPanel, "growx");
        add(previewContainer, "growx");
        add(queueSection, "grow");

        eventBridge.subscribe(SettingsUpdatedEvent.class, event ->
                videoPreviewPanel.setDefaultOutputDirectory(event.settings().downloadDirectory()));
    }

    private void handleProbeRequest(String url, boolean ignorePlaylist) {
        urlInputPanel.setLoading(true);
        previewCards.show(previewContainer, CARD_LOADING);

        try {
            probeMediaUseCase.probeAsync(url, ignorePlaylist).whenComplete((result, err) ->
                    SwingUtilities.invokeLater(() -> {
                        urlInputPanel.setLoading(false);
                        if (err != null) {
                            previewCards.show(previewContainer, CARD_EMPTY);
                            Throwable root = (err.getCause() != null) ? err.getCause() : err;
                            JOptionPane.showMessageDialog(
                                    this,
                                    root.getMessage() != null ? root.getMessage() : root.toString(),
                                    "Unable to Fetch Media Info",
                                    JOptionPane.ERROR_MESSAGE
                            );
                            return;
                        }
                        renderProbeResult(result);
                    }));
        } catch (RuntimeException ex) {
            urlInputPanel.setLoading(false);
            previewCards.show(previewContainer, CARD_EMPTY);
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid URL", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void renderProbeResult(MediaProbeResult result) {
        switch (result) {
            case MediaProbeResult.SingleVideo single -> {
                videoPreviewPanel.displayItem(single.item());
                previewCards.show(previewContainer, CARD_VIDEO);
            }
            case MediaProbeResult.Playlist playlist -> {
                this.currentPlaylist = playlist.playlist();
                playlistTitleLabel.setText(currentPlaylist.title());
                playlistMetaLabel.setText(
                        currentPlaylist.uploader() + "  ·  " + currentPlaylist.count() + " downloadable videos"
                );
                previewCards.show(previewContainer, CARD_PLAYLIST);
                openPlaylistPicker();
            }
        }
    }

    private void openPlaylistPicker() {
        if (currentPlaylist == null) {
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        PlaylistPickerDialog dialog = new PlaylistPickerDialog(
                owner,
                currentPlaylist,
                settingsUseCase.getSettings().downloadDirectory()
        );
        List<DownloadSelection> selections = dialog.showAndCollectSelections();
        if (!selections.isEmpty()) {
            enqueueSelections(selections);
        }
    }

    private void enqueueSelections(List<DownloadSelection> selections) {
        for (DownloadSelection sel : selections) {
            String quality = sel.usesCustomFormat() ? "Format " + sel.customFormatId() : sel.preset().displayName();
            stagedQueueModel.addElement(sel.title() + "   [" + quality + "]  →  " + sel.outputDirectory());
        }
        queueHeaderLabel.setText("Download Queue (" + stagedQueueModel.size() + ") — live execution coming in Phase 4");
        eventBridge.dispatch(StatusMessageEvent.success(
                selections.size() == 1
                        ? "Queued: " + selections.getFirst().title()
                        : "Queued " + selections.size() + " videos from playlist"
        ));
    }

    private static JPanel wrapCard(JPanel inner) {
        JPanel wrapper = new JPanel(new MigLayout("insets 0 18 0 18, fillx", "[grow, fill]", "[]"));
        wrapper.add(inner, "growx");
        return wrapper;
    }

    private JPanel buildEmptyCard() {
        JPanel card = new JPanel(new MigLayout("insets 22 24 22 24, wrap 1, align center", "[center]", "[]6[]"));
        card.putClientProperty("FlatLaf.style", "arc: 14; border: 1,1,1,1,$Component.borderColor,1,14");

        JLabel title = new JLabel("Paste a YouTube Video or Playlist Link Above");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 15f));

        JLabel desc = new JLabel("YTD4j will inspect available resolutions, audio streams, and playlist entries before downloading.");
        desc.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        card.add(title);
        card.add(desc);
        return wrapCard(card);
    }

    private JPanel buildLoadingCard() {
        JPanel card = new JPanel(new MigLayout("insets 26 24 26 24, wrap 1, align center", "[center, 360!]", "[]10[]"));
        card.putClientProperty("FlatLaf.style", "arc: 14; border: 1,1,1,1,$Component.borderColor,1,14");

        JLabel label = new JLabel("Inspecting media metadata with yt-dlp...");
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));

        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);

        card.add(label);
        card.add(bar, "growx");
        return wrapCard(card);
    }

    private JPanel buildPlaylistSummaryCard() {
        JPanel card = new JPanel(new MigLayout("insets 18 20 18 20, fillx", "[grow, fill]12[]", "[]4[]"));
        card.putClientProperty("FlatLaf.style", "arc: 14; border: 1,1,1,1,$Component.borderColor,1,14");

        JButton pickButton = new JButton("Choose Videos from Playlist...");
        pickButton.putClientProperty("FlatLaf.styleClass", "default");
        pickButton.addActionListener(e -> openPlaylistPicker());

        card.add(playlistTitleLabel, "cell 0 0, growx");
        card.add(playlistMetaLabel, "cell 0 1, growx");
        card.add(pickButton, "cell 1 0 1 2, aligny center, height 36!");
        return wrapCard(card);
    }
}
