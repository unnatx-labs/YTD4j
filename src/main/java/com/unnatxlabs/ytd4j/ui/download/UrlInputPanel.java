package com.unnatxlabs.ytd4j.ui.download;

import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Top URL entry bar supporting clipboard paste, keyboard focus shortcuts, single-video override, and async probing.
 */
public final class UrlInputPanel extends JPanel {

    private final JTextField urlField;
    private final JButton pasteButton;
    private final JButton fetchButton;
    private final JCheckBox singleVideoOnlyCheck;
    private final BiConsumer<String, Boolean> onProbeRequested;

    public UrlInputPanel(BiConsumer<String, Boolean> onProbeRequested) {
        super(new MigLayout("insets 14 18 10 18, fillx", "[grow, fill]8[]8[]", "[]8[]"));
        this.onProbeRequested = Objects.requireNonNull(onProbeRequested, "onProbeRequested must not be null");

        this.urlField = new JTextField();
        this.urlField.putClientProperty("JTextField.placeholderText",
                "Paste or drag-and-drop a YouTube video or playlist URL... (Ctrl+L)");
        this.urlField.putClientProperty("JTextField.showClearButton", true);
        this.urlField.addActionListener(e -> submitUrl());

        this.pasteButton = new JButton("Paste");
        this.pasteButton.setToolTipText("Paste URL from clipboard and fetch info (Ctrl+Shift+V)");
        this.pasteButton.addActionListener(e -> pasteFromClipboard());

        this.fetchButton = new JButton("Fetch Info");
        this.fetchButton.putClientProperty("FlatLaf.styleClass", "default");
        this.fetchButton.addActionListener(e -> submitUrl());

        this.singleVideoOnlyCheck = new JCheckBox("Single video only (ignore &list= playlist parameter)");
        this.singleVideoOnlyCheck.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        add(urlField, "growx, height 36!");
        add(pasteButton, "height 36!, width 82!");
        add(fetchButton, "height 36!, width 112!, wrap");
        add(singleVideoOnlyCheck, "span 3");
    }

    public void setLoading(boolean loading) {
        urlField.setEnabled(!loading);
        pasteButton.setEnabled(!loading);
        singleVideoOnlyCheck.setEnabled(!loading);
        fetchButton.setEnabled(!loading);
        fetchButton.setText(loading ? "Fetching..." : "Fetch Info");
    }

    public void focusUrlField() {
        urlField.requestFocusInWindow();
        urlField.selectAll();
    }

    public void submitExternalUrl(String url) {
        if (url != null && !url.isBlank()) {
            urlField.setText(url.trim());
            submitUrl();
        }
    }

    public void pasteFromClipboard() {
        try {
            Object data = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
            if (data instanceof String text && !text.isBlank()) {
                String trimmed = text.trim();
                urlField.setText(trimmed);
                if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                    submitUrl();
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void submitUrl() {
        String url = urlField.getText();
        if (url != null && !url.isBlank()) {
            onProbeRequested.accept(url.trim(), singleVideoOnlyCheck.isSelected());
        }
    }
}
