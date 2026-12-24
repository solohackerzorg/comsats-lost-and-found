package com.comsats.lostandfound.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * Welcome screen with the university emblem.
 *
 * <p>Students enter without a password. The administrator account for this
 * university project is {@code admin} / {@code admin123} and is documented in
 * the README so the teacher can test the approval flow.</p>
 */
public class LoginDialog extends JDialog {

    private Role chosenRole;

    public LoginDialog() {
        setTitle("COMSATS Lost and Found - Welcome");
        setModal(true);
        setResizable(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(28, 36, 28, 36));

        JPanel header = new JPanel();
        header.setBackground(Color.WHITE);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel logo = ComsatsLogo.label(110);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(logo);
        header.add(Box.createVerticalStrut(14));

        JLabel university = new JLabel("COMSATS University Islamabad");
        university.setFont(Theme.HEADING);
        university.setForeground(Theme.PURPLE);
        university.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(university);

        JLabel title = new JLabel("Lost and Found Management System");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(Box.createVerticalStrut(4));
        header.add(title);

        JLabel subtitle = new JLabel("Report a lost item, hand in a found item, and get belongings back to their owners.");
        subtitle.setFont(Theme.BODY);
        subtitle.setForeground(Theme.MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.add(Box.createVerticalStrut(6));
        header.add(subtitle);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(24, 30, 8, 30));

        JTextField username = Theme.textField(22);
        username.setText("admin");
        JPasswordField password = new JPasswordField(22);
        password.setFont(Theme.BODY);
        password.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));

        form.add(Theme.label("ADMINISTRATOR USERNAME"));
        form.add(username);
        form.add(Theme.label("ADMINISTRATOR PASSWORD"));
        form.add(password);
        root.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setBackground(Color.WHITE);
        buttons.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        JButton studentButton = Theme.secondaryButton("Continue as Student");
        JButton adminButton = Theme.primaryButton("Login as Administrator");
        buttons.add(studentButton);
        buttons.add(adminButton);
        root.add(buttons, BorderLayout.SOUTH);

        studentButton.addActionListener(e -> {
            chosenRole = Role.STUDENT;
            dispose();
        });

        adminButton.addActionListener(e -> {
            String user = username.getText().trim();
            String pass = new String(password.getPassword());
            if (user.equals("admin") && pass.equals("admin123")) {
                chosenRole = Role.ADMIN;
                dispose();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Wrong administrator username or password.\n"
                                + "For this project use admin / admin123, or continue as a student.",
                        "Login failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        getRootPane().setDefaultButton(adminButton);
        setContentPane(root);
        setPreferredSize(new Dimension(640, 560));
        pack();
        setLocationRelativeTo(null);
    }

    /** Shows the dialog and returns the chosen role, or null if closed. */
    public Role showAndGetRole() {
        setVisible(true);
        return chosenRole;
    }
}
