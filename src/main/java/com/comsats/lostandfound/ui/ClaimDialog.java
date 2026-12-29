package com.comsats.lostandfound.ui;

import com.comsats.lostandfound.model.Claim;
import com.comsats.lostandfound.model.Item;
import com.comsats.lostandfound.service.LostAndFoundService;
import com.comsats.lostandfound.util.Validators;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * "This is mine" form. The proof field is the heart of the system: only the
 * real owner knows a private detail, and the desk checks it before handing
 * the item over.
 */
public class ClaimDialog extends JDialog {

    private final LostAndFoundService service;
    private final Item item;
    private Claim savedClaim;

    private final JTextField nameField = Theme.textField(28);
    private final JTextField registrationField = Theme.textField(28);
    private final JTextField phoneField = Theme.textField(28);
    private final JTextField emailField = Theme.textField(28);
    private final JTextArea proofArea = new JTextArea(4, 28);

    public ClaimDialog(JFrame owner, LostAndFoundService service, Item item) {
        super(owner, "Claim Item " + item.getId(), true);
        this.service = service;
        this.item = item;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        JPanel header = new JPanel(new BorderLayout(6, 4));
        header.setBackground(Theme.BLUE_LIGHT);
        header.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));
        JLabel heading = new JLabel("Claim: " + item.getTitle());
        heading.setFont(Theme.HEADING);
        heading.setForeground(Theme.PURPLE);
        JLabel sub = new JLabel(item.getId() + "  •  " + item.getCategory() + "  •  "
                + item.getLocation() + ", " + item.getCampus() + " Campus");
        sub.setFont(Theme.SMALL);
        sub.setForeground(Theme.MUTED);
        header.add(heading, BorderLayout.NORTH);
        header.add(sub, BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 22, 8, 22));

        proofArea.setFont(Theme.BODY);
        proofArea.setLineWrap(true);
        proofArea.setWrapStyleWord(true);
        JScrollPane proofScroll = new JScrollPane(proofArea);
        proofScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        proofScroll.setPreferredSize(new Dimension(320, 92));
        proofScroll.setMinimumSize(new Dimension(320, 92));

        int row = 0;
        addRow(form, row++, "Your full name *", nameField);
        addRow(form, row++, "Registration no. *", registrationField);
        addRow(form, row++, "Mobile number *", phoneField);
        addRow(form, row++, "Email *", emailField);
        addRow(form, row++, "Proof of ownership *", proofScroll);

        JLabel hint = new JLabel("<html>Describe a private detail only the owner would know,<br>"
                + "for example the lock-screen photo, a mark inside the bag,<br>"
                + "or the exact contents. The desk verifies it before handover.</html>");
        hint.setFont(Theme.SMALL);
        hint.setForeground(Theme.MUTED);
        GridBagConstraints hintConstraints = new GridBagConstraints();
        hintConstraints.gridx = 1;
        hintConstraints.gridy = row;
        hintConstraints.anchor = GridBagConstraints.WEST;
        hintConstraints.insets = new Insets(4, 0, 8, 0);
        form.add(hint, hintConstraints);

        root.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        buttons.setBackground(Color.WHITE);
        JButton cancel = Theme.secondaryButton("Cancel");
        JButton submit = Theme.primaryButton("Submit Claim");
        buttons.add(cancel);
        buttons.add(submit);
        root.add(buttons, BorderLayout.SOUTH);

        cancel.addActionListener(e -> dispose());
        submit.addActionListener(e -> save());

        setContentPane(root);
        setPreferredSize(new Dimension(560, 560));
        pack();
        setLocationRelativeTo(owner);
    }

    private void addRow(JPanel form, int row, String labelText, java.awt.Component field) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(5, 0, 5, 14);
        form.add(Theme.label(labelText.toUpperCase()), labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.weightx = 1;
        fieldConstraints.insets = new Insets(5, 0, 5, 0);
        form.add(field, fieldConstraints);
    }

    private void save() {
        String problem = null;
        if (Validators.isBlank(nameField.getText())) {
            problem = "Please enter your full name.";
        } else if (!Validators.isValidRegistrationNo(registrationField.getText())) {
            problem = "Please enter a valid registration number, for example SP22-BCS-041.";
        } else if (!Validators.isValidPhone(phoneField.getText())) {
            problem = "Please enter a valid Pakistani mobile number, for example 0300-1234567.";
        } else if (!Validators.isValidEmail(emailField.getText())) {
            problem = "Please enter a valid email address.";
        } else if (Validators.isBlank(proofArea.getText())) {
            problem = "Please describe a private detail that proves the item is yours.";
        }

        if (problem != null) {
            JOptionPane.showMessageDialog(this, problem, "Please check the form",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        savedClaim = service.addClaim(item.getId(), nameField.getText(),
                registrationField.getText(), phoneField.getText(), emailField.getText(),
                proofArea.getText());
        if (savedClaim == null) {
            JOptionPane.showMessageDialog(this,
                    "This claim could not be accepted. You may already have a pending "
                            + "claim on this item, or the item is no longer available.",
                    "Claim not accepted", JOptionPane.WARNING_MESSAGE);
            return;
        }
        dispose();
    }

    public Claim showAndGetClaim() {
        setVisible(true);
        return savedClaim;
    }
}
