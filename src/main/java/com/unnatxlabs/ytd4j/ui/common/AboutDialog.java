package com.unnatxlabs.ytd4j.ui.common;

import com.unnatxlabs.ytd4j.domain.model.AppMetadata;
import net.miginfocom.swing.MigLayout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.Frame;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URI;

/**
 * Clean modal displaying application identity, version, runtime details, and license.
 */
public final class AboutDialog extends JDialog {

    private static final Logger log = LoggerFactory.getLogger(AboutDialog.class);

    public AboutDialog(Frame owner, AppMetadata metadata) {
        super(owner, "About " + metadata.name(), true);
        setResizable(false);

        JPanel content = new JPanel(new MigLayout("insets 24, wrap 1, fillx", "[grow, fill]", "[]14[]14[]20[]"));

        JLabel titleLabel = new JLabel(metadata.name());
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 22f));

        JLabel subtitleLabel = new JLabel("Cross-platform YouTube video & playlist downloader");
        subtitleLabel.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");

        JPanel brandHeader = new JPanel(new MigLayout("insets 0, fillx", "[]14[grow, fill]", "[]2[]"));
        brandHeader.add(new JLabel(AppIcons.appLogo(44)), "cell 0 0 1 2, aligny center");
        brandHeader.add(titleLabel, "cell 1 0");
        brandHeader.add(subtitleLabel, "cell 1 1");

        JPanel details = new JPanel(new MigLayout("insets 0, wrap 2", "[right]12[grow, fill]", "[]6[]6[]6[]"));
        details.add(mutedLabel("Version:"));
        details.add(new JLabel(metadata.version()));

        details.add(mutedLabel("Organization:"));
        details.add(new JLabel(metadata.organization()));

        details.add(mutedLabel("Java Runtime:"));
        details.add(new JLabel(System.getProperty("java.version") + " (" + System.getProperty("os.name") + ")"));

        details.add(mutedLabel("License:"));
        details.add(new JLabel("MIT License"));

        details.add(mutedLabel("Repository:"));
        JLabel repoLink = createLinkLabel(metadata.repositoryUrl());
        details.add(repoLink);

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(closeButton);

        content.add(brandHeader, "growx");
        content.add(new JSeparator(), "growx");
        content.add(details, "growx");
        content.add(closeButton, "alignx right, width 90!");

        setContentPane(content);
        pack();
        setMinimumSize(getPreferredSize());
        setLocationRelativeTo(owner);
    }

    private static JLabel mutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.putClientProperty("FlatLaf.style", "foreground: $Label.disabledForeground");
        return label;
    }

    private static JLabel createLinkLabel(String url) {
        JLabel label = new JLabel("<html><a href=''>" + url + "</a></html>");
        label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        label.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    try {
                        Desktop.getDesktop().browse(URI.create(url));
                    } catch (Exception ex) {
                        log.warn("Unable to open URL {}", url, ex);
                    }
                }
            }
        });
        return label;
    }
}
