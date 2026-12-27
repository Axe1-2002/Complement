package com.hepl.axal.client.mail;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;

public class MailClient {
    private final JFrame frame = new JFrame("Mail Client");
    private final JTextField incomingHost = new JTextField("localhost", 14);
    private final JTextField incomingPort = new JTextField("993", 5);
    private final JComboBox<String> incomingProtocol = new JComboBox<>(new String[]{"IMAP", "POP3"});
    private final JCheckBox incomingSsl = new JCheckBox("Incoming SSL/TLS", true);
    private final JTextField smtpHost = new JTextField("localhost", 14);
    private final JTextField smtpPort = new JTextField("587", 5);
    private final JCheckBox smtpSsl = new JCheckBox("SMTP SSL", false);
    private final JCheckBox smtpStartTls = new JCheckBox("SMTP STARTTLS", true);
    private final JTextField username = new JTextField(16);
    private final JPasswordField password = new JPasswordField(16);
    private final JTextField pollSeconds = new JTextField("300", 5);

    private final DefaultListModel<MailMessage> inboxModel = new DefaultListModel<>();
    private final JList<MailMessage> inboxList = new JList<>(inboxModel);
    private final JTextArea messageBody = new JTextArea();
    private final JTextArea routeHeaders = new JTextArea();
    private final DefaultListModel<MailAttachment> receivedAttachmentModel = new DefaultListModel<>();
    private final JList<MailAttachment> receivedAttachmentList = new JList<>(receivedAttachmentModel);
    private final JButton saveReceivedAttachment = new JButton("Save as...");
    private final JButton openReceivedAttachment = new JButton("Open");
    private final JTextField recipient = new JTextField();
    private final JTextField subject = new JTextField();
    private final JTextArea composeBody = new JTextArea();
    private final DefaultListModel<File> attachmentModel = new DefaultListModel<>();
    private MailConfig config;
    private boolean refreshRunning;
    private Timer pollTimer;

    private MailClient() {
        buildWindow();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception exception) {
                System.err.println("Could not load system look and feel: " + exception.getMessage());
            }
            new MailClient().frame.setVisible(true);
        });
    }

    private void buildWindow() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(900, 650));
        frame.setSize(1050, 760);
        frame.setLocationByPlatform(true);

        incomingProtocol.addActionListener(event -> updateIncomingPort());
        incomingSsl.addActionListener(event -> updateIncomingPort());
        smtpSsl.addActionListener(event -> {
            if (smtpSsl.isSelected()) {
                smtpStartTls.setSelected(false);
                smtpPort.setText("465");
            } else if (!smtpStartTls.isSelected()) {
                smtpPort.setText("25");
            }
        });
        smtpStartTls.addActionListener(event -> {
            if (smtpStartTls.isSelected()) {
                smtpSsl.setSelected(false);
                smtpPort.setText("587");
            } else if (!smtpSsl.isSelected()) {
                smtpPort.setText("25");
            }
        });

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        root.add(buildConnectionPanel(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Inbox", buildInboxPanel());
        tabs.addTab("Compose", buildComposePanel());
        root.add(tabs, BorderLayout.CENTER);
        frame.setContentPane(root);

        int pollMillis = (int) Duration.ofMinutes(5).toMillis();
        pollTimer = new Timer(pollMillis, event -> refreshInbox(false));
        pollTimer.start();
    }

    private void updateIncomingPort() {
        boolean imap = "IMAP".equals(incomingProtocol.getSelectedItem());
        incomingPort.setText(imap
                ? (incomingSsl.isSelected() ? "993" : "143")
                : (incomingSsl.isSelected() ? "995" : "110"));
    }

    private JPanel buildConnectionPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 4, 6, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Account and server settings"));
        panel.add(new JLabel("Incoming server"));
        panel.add(incomingHost);
        panel.add(new JLabel("Incoming port"));
        panel.add(incomingPort);
        panel.add(new JLabel("Protocol"));
        panel.add(incomingProtocol);
        panel.add(incomingSsl);
        panel.add(new JLabel());
        panel.add(new JLabel("SMTP server"));
        panel.add(smtpHost);
        panel.add(new JLabel("SMTP port"));
        panel.add(smtpPort);
        panel.add(new JLabel("Email / username"));
        panel.add(username);
        panel.add(new JLabel("Password"));
        panel.add(password);
        panel.add(smtpSsl);
        panel.add(smtpStartTls);
        panel.add(new JLabel("Poll interval (seconds)"));
        panel.add(pollSeconds);
        JButton connect = new JButton("Connect / refresh");
        connect.addActionListener(event -> connectAndRefresh());
        panel.add(connect);
        return panel;
    }

    private JPanel buildInboxPanel() {
        inboxList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        inboxList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedMessage();
            }
        });

        messageBody.setEditable(false);
        messageBody.setLineWrap(true);
        messageBody.setWrapStyleWord(true);
        routeHeaders.setEditable(false);
        routeHeaders.setLineWrap(true);
        routeHeaders.setWrapStyleWord(true);
        JTabbedPane messageTabs = new JTabbedPane();
        messageTabs.addTab("Message", new JScrollPane(messageBody));
        messageTabs.addTab("Route (Received headers)", new JScrollPane(routeHeaders));

        receivedAttachmentList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        receivedAttachmentList.addListSelectionListener(event -> updateReceivedAttachmentButtons());
        saveReceivedAttachment.setEnabled(false);
        openReceivedAttachment.setEnabled(false);
        saveReceivedAttachment.addActionListener(event -> saveSelectedAttachment());
        openReceivedAttachment.addActionListener(event -> openSelectedAttachment());
        JPanel attachmentActions = new JPanel();
        attachmentActions.add(saveReceivedAttachment);
        attachmentActions.add(openReceivedAttachment);
        JPanel attachmentsPanel = new JPanel(new BorderLayout(4, 4));
        attachmentsPanel.setBorder(BorderFactory.createTitledBorder("Attachments"));
        attachmentsPanel.add(new JScrollPane(receivedAttachmentList), BorderLayout.CENTER);
        attachmentsPanel.add(attachmentActions, BorderLayout.SOUTH);
        JPanel messagePanel = new JPanel(new BorderLayout());
        messagePanel.add(messageTabs, BorderLayout.CENTER);
        messagePanel.add(attachmentsPanel, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(inboxList), messagePanel);
        split.setResizeWeight(0.3);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildComposePanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        JPanel fields = new JPanel(new GridLayout(0, 1, 4, 4));
        fields.add(new JLabel("To"));
        fields.add(recipient);
        fields.add(new JLabel("Subject"));
        fields.add(subject);
        panel.add(fields, BorderLayout.NORTH);

        composeBody.setLineWrap(true);
        composeBody.setWrapStyleWord(true);
        panel.add(new JScrollPane(composeBody), BorderLayout.CENTER);

        JList<File> attachments = new JList<>(attachmentModel);
        JPanel attachmentPanel = new JPanel(new BorderLayout(6, 6));
        attachmentPanel.setBorder(BorderFactory.createTitledBorder("Attachments"));
        attachmentPanel.add(new JScrollPane(attachments), BorderLayout.CENTER);
        JPanel actions = new JPanel();
        JButton addAttachment = new JButton("Add file");
        addAttachment.addActionListener(event -> {
            javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
            chooser.setMultiSelectionEnabled(true);
            if (chooser.showOpenDialog(frame) == javax.swing.JFileChooser.APPROVE_OPTION) {
                for (File file : chooser.getSelectedFiles()) {
                    attachmentModel.addElement(file);
                }
            }
        });
        JButton removeAttachment = new JButton("Remove selected");
        removeAttachment.addActionListener(event -> {
            for (File file : attachments.getSelectedValuesList()) {
                attachmentModel.removeElement(file);
            }
        });
        JButton send = new JButton("Send");
        send.addActionListener(event -> sendMessage());
        actions.add(addAttachment);
        actions.add(removeAttachment);
        actions.add(send);
        attachmentPanel.add(actions, BorderLayout.SOUTH);
        panel.add(attachmentPanel, BorderLayout.SOUTH);
        return panel;
    }

    private void connectAndRefresh() {
        try {
            int interval = Integer.parseInt(pollSeconds.getText().trim());
            if (interval < 10) {
                throw new IllegalArgumentException("Polling interval must be at least 10 seconds.");
            }
            config = new MailConfig(
                    (String) incomingProtocol.getSelectedItem(),
                    incomingHost.getText().trim(),
                    Integer.parseInt(incomingPort.getText().trim()),
                    incomingSsl.isSelected(),
                    smtpHost.getText().trim(),
                    Integer.parseInt(smtpPort.getText().trim()),
                    smtpSsl.isSelected(),
                    smtpStartTls.isSelected(),
                    username.getText().trim(),
                    new String(password.getPassword()),
                    interval);
            pollTimer.setDelay(interval * 1000);
            pollTimer.setInitialDelay(interval * 1000);
            pollTimer.restart();
            refreshInbox(true);
        } catch (NumberFormatException exception) {
            showError("Ports and polling interval must be valid numbers.");
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    private void refreshInbox(boolean showSuccess) {
        if (config == null || refreshRunning) {
            return;
        }
        refreshRunning = true;
        new SwingWorker<List<MailMessage>, Void>() {
            @Override
            protected List<MailMessage> doInBackground() throws Exception {
                return MailService.receive(config);
            }

            @Override
            protected void done() {
                refreshRunning = false;
                try {
                    List<MailMessage> messages = get();
                    inboxModel.clear();
                    messages.forEach(inboxModel::addElement);
                    if (!messages.isEmpty()) {
                        inboxList.setSelectedIndex(0);
                    } else {
                        messageBody.setText("");
                        routeHeaders.setText("");
                        receivedAttachmentModel.clear();
                    }
                    if (showSuccess) {
                        JOptionPane.showMessageDialog(frame,
                                "Loaded " + messages.size() + " message(s).");
                    }
                } catch (Exception exception) {
                    showError("Could not retrieve mail: " + rootMessage(exception));
                }
            }
        }.execute();
    }

    private void sendMessage() {
        if (config == null) {
            showError("Connect to your mail account before sending.");
            return;
        }
        String to = recipient.getText().trim();
        if (to.isEmpty()) {
            showError("Enter at least one recipient.");
            return;
        }
        List<File> attachments = new ArrayList<>();
        for (int i = 0; i < attachmentModel.size(); i++) {
            attachments.add(attachmentModel.get(i));
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                MailService.send(config, to, subject.getText(), composeBody.getText(), attachments);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(frame, "Message sent.");
                    recipient.setText("");
                    subject.setText("");
                    composeBody.setText("");
                    attachmentModel.clear();
                } catch (Exception exception) {
                    showError("Could not send mail: " + rootMessage(exception));
                }
            }
        }.execute();
    }

    private void showSelectedMessage() {
        MailMessage message = inboxList.getSelectedValue();
        messageBody.setText(message == null ? "" : message.body());
        routeHeaders.setText(message == null ? "" : message.routeHeaders());
        receivedAttachmentModel.clear();
        if (message != null) {
            message.attachments().forEach(receivedAttachmentModel::addElement);
        }
        updateReceivedAttachmentButtons();
        messageBody.setCaretPosition(0);
        routeHeaders.setCaretPosition(0);
    }

    private void updateReceivedAttachmentButtons() {
        boolean selected = receivedAttachmentList.getSelectedValue() != null;
        saveReceivedAttachment.setEnabled(selected);
        openReceivedAttachment.setEnabled(selected);
    }

    private void saveSelectedAttachment() {
        MailAttachment attachment = receivedAttachmentList.getSelectedValue();
        if (attachment == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(attachment.fileName()));
        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File destination = chooser.getSelectedFile();
        if (destination.exists()) {
            int overwrite = JOptionPane.showConfirmDialog(frame,
                    "Replace the existing file?", "Confirm overwrite", JOptionPane.YES_NO_OPTION);
            if (overwrite != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            Files.copy(attachment.cachedFile().toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception exception) {
            showError("Could not save attachment: " + rootMessage(exception));
        }
    }

    private void openSelectedAttachment() {
        MailAttachment attachment = receivedAttachmentList.getSelectedValue();
        if (attachment == null) {
            return;
        }
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            showError("Opening files is not supported on this computer. Use Save as... instead.");
            return;
        }
        try {
            Desktop.getDesktop().open(attachment.cachedFile());
        } catch (Exception exception) {
            showError("Could not open attachment: " + rootMessage(exception));
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(frame, message, "Mail Client", JOptionPane.ERROR_MESSAGE);
    }

    private String rootMessage(Exception exception) {
        Throwable cause = exception;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }
}
