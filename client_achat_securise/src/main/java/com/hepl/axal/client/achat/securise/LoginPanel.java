package com.hepl.axal.client.achat.securise;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

final class LoginPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JTextField lastName = new JTextField(12);
    private final JTextField firstName = new JTextField(12);
    private final JTextField clientNumber = new JTextField(8);
    private final JButton loginButton = new JButton("Entrer en session");
    private final JButton cancelButton = new JButton("Annuler la session");
    private final JLabel clientStatus = new JLabel("Aucun client connecté.");

    LoginPanel() {
        super(new GridBagLayout());
        setBorder(BorderFactory.createTitledBorder("Authentification sécurisée"));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(3, 5, 3, 5);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        addField(constraints, 0, "Nom :", lastName);
        addField(constraints, 2, "Prénom :", firstName);
        addField(constraints, 4, "N° client :", clientNumber);
        constraints.gridx = 6;
        constraints.gridy = 0;
        constraints.weightx = 0;
        add(loginButton, constraints);
        constraints.gridx = 7;
        add(cancelButton, constraints);
        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.gridwidth = 8;
        add(clientStatus, constraints);
    }

    private void addField(GridBagConstraints constraints, int x,
                          String label, JTextField field) {
        constraints.gridx = x;
        constraints.gridy = 0;
        constraints.gridwidth = 1;
        constraints.weightx = 0;
        add(new JLabel(label), constraints);
        constraints.gridx = x + 1;
        constraints.weightx = 1;
        add(field, constraints);
    }

    String lastName() {
        return lastName.getText().trim();
    }

    String firstName() {
        return firstName.getText().trim();
    }

    String clientNumber() {
        return clientNumber.getText().trim();
    }

    void setClientStatus(String message) {
        clientStatus.setText(message);
    }

    void clear() {
        lastName.setText("");
        firstName.setText("");
        clientNumber.setText("");
        setClientStatus("Aucun client connecté.");
    }

    void setConnected(boolean connected) {
        lastName.setEnabled(!connected);
        firstName.setEnabled(!connected);
        clientNumber.setEnabled(!connected);
        loginButton.setEnabled(!connected);
        cancelButton.setEnabled(connected);
    }

    void setBusy(boolean busy) {
        if (busy) {
            lastName.setEnabled(false);
            firstName.setEnabled(false);
            clientNumber.setEnabled(false);
            loginButton.setEnabled(false);
            cancelButton.setEnabled(false);
        }
    }

    void onLogin(Runnable action) {
        loginButton.addActionListener(event -> action.run());
    }

    void onCancel(Runnable action) {
        cancelButton.addActionListener(event -> action.run());
    }
}
