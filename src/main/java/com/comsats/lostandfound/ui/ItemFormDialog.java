package com.comsats.lostandfound.ui;

import com.comsats.lostandfound.model.Item;
import com.comsats.lostandfound.model.ItemType;
import com.comsats.lostandfound.service.LostAndFoundService;
import com.comsats.lostandfound.util.Validators;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
import java.time.LocalDate;

/**
 * Report form used for both "I lost something" and "I found something",
 * and for editing an existing report.
 */
public class ItemFormDialog extends JDialog {

    private final LostAndFoundService service;
    private final ItemType type;
    private final Item editing; // null when creating a new report
    private Item savedItem;

    private final JTextField titleField = Theme.textField(28);
    private final JComboBox<String> categoryBox = new JComboBox<>(LostAndFoundService.CATEGORIES);
    private final JTextField colourField = Theme.textField(28);
    private final JTextField brandField = Theme.textField(28);
    private final JTextArea descriptionArea = new JTextArea(3, 28);
    private final JComboBox<String> locationBox = new JComboBox<>(LostAndFoundService.LOCATIONS);
    private final JComboBox<String> campusBox = new JComboBox<>(LostAndFoundService.CAMPUSES);
    private final JTextField dateField = Theme.textField(28);
    private final JTextField nameField = Theme.textField(28);
    private final JTextField registrationField = Theme.textField(28);
    private final JTextField phoneField = Theme.textField(28);
    private final JTextField emailField = Theme.textField(28);

    public ItemFormDialog(JFrame owner, LostAndFoundService service, ItemType type, Item editing) {
        super(owner, editing == null
                ? (type == ItemType.LOST ? "Report a Lost Item" : "Report a Found Item")
                : "Edit Report " + editing.getId(), true);
        this.service = service;
        this.type = type;
        this.editing = editing;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 10));
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, Theme.PURPLE));
        header.add(ComsatsLogo.label(46));
        JPanel headerText = new JPanel(new BorderLayout());
        headerText.setBackground(Color.WHITE);
        JLabel heading = new JLabel(editing == null
                ? (type == ItemType.LOST ? "Report a Lost Item" : "Report a Found Item")
                : "Edit Report");
        heading.setFont(Theme.HEADING);
        heading.setForeground(Theme.PURPLE);
        JLabel sub = new JLabel("COMSATS University Islamabad  •  Lost and Found Desk");
        sub.setFont(Theme.SMALL);
        sub.setForeground(Theme.MUTED);
        headerText.add(heading, BorderLayout.NORTH);
        headerText.add(sub, BorderLayout.SOUTH);
        header.add(headerText);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 22, 8, 22));

        descriptionArea.setFont(Theme.BODY);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        descriptionScroll.setPreferredSize(new Dimension(320, 74));
        descriptionScroll.setMinimumSize(new Dimension(320, 74));

        for (JComboBox<String> box : java.util.List.of(categoryBox, locationBox, campusBox)) {
            box.setFont(Theme.BODY);
            box.setBackground(Color.WHITE);
        }

        int row = 0;
        addRow(form, row++, "Item title *", titleField);
        addRow(form, row++, "Category *", categoryBox);
        addRow(form, row++, "Colour", colourField);
        addRow(form, row++, "Brand", brandField);
        addRow(form, row++, "Description *", descriptionScroll);
        addRow(form, row++, type == ItemType.LOST ? "Last seen at *" : "Found at *", locationBox);
        addRow(form, row++, "Campus *", campusBox);
        addRow(form, row++, "Date (yyyy-MM-dd) *", dateField);
        addRow(form, row++, "Your full name *", nameField);
        addRow(form, row++, "Registration no. *", registrationField);
        addRow(form, row++, "Mobile number *", phoneField);
        addRow(form, row++, "Email *", emailField);

        root.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        buttons.setBackground(Color.WHITE);
        JButton cancel = Theme.secondaryButton("Cancel");
        JButton save = Theme.primaryButton(editing == null ? "Submit Report" : "Save Changes");
        buttons.add(cancel);
        buttons.add(save);
        root.add(buttons, BorderLayout.SOUTH);

        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> save());

        if (editing != null) {
            titleField.setText(editing.getTitle());
            categoryBox.setSelectedItem(editing.getCategory());
            colourField.setText(editing.getColour());
            brandField.setText(editing.getBrand());
            descriptionArea.setText(editing.getDescription());
            locationBox.setSelectedItem(editing.getLocation());
            campusBox.setSelectedItem(editing.getCampus());
            dateField.setText(editing.getDate().format(Validators.DATE_FORMAT));
            nameField.setText(editing.getReporterName());
            registrationField.setText(editing.getRegistrationNo());
            phoneField.setText(editing.getPhone());
            emailField.setText(editing.getEmail());
        } else {
            dateField.setText(LocalDate.now().format(Validators.DATE_FORMAT));
        }

        setContentPane(root);
        setPreferredSize(new Dimension(560, 800));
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
        String problem = validateInput();
        if (problem != null) {
            JOptionPane.showMessageDialog(this, problem, "Please check the form",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        LocalDate date = Validators.parsePastOrToday(dateField.getText());
        if (editing == null) {
            savedItem = service.addItem(type, titleField.getText(),
                    (String) categoryBox.getSelectedItem(), colourField.getText(),
                    brandField.getText(), descriptionArea.getText(),
                    (String) locationBox.getSelectedItem(),
                    (String) campusBox.getSelectedItem(), date, nameField.getText(),
                    registrationField.getText(), phoneField.getText(), emailField.getText());
        } else {
            editing.setTitle(Validators.clean(titleField.getText()));
            editing.setCategory((String) categoryBox.getSelectedItem());
            editing.setColour(Validators.clean(colourField.getText()));
            editing.setBrand(Validators.clean(brandField.getText()));
            editing.setDescription(Validators.clean(descriptionArea.getText()));
            editing.setLocation((String) locationBox.getSelectedItem());
            editing.setCampus((String) campusBox.getSelectedItem());
            editing.setDate(date);
            editing.setReporterName(Validators.clean(nameField.getText()));
            editing.setRegistrationNo(Validators.clean(registrationField.getText()).toUpperCase());
            editing.setPhone(Validators.clean(phoneField.getText()));
            editing.setEmail(Validators.clean(emailField.getText()).toLowerCase());
            service.updateItem(editing);
            savedItem = editing;
        }
        dispose();
    }

    /** Returns the first problem found, or null when everything is fine. */
    private String validateInput() {
        if (Validators.isBlank(titleField.getText())) {
            return "Please enter the item title.";
        }
        if (Validators.isBlank(descriptionArea.getText())) {
            return "Please describe the item so it can be recognised.";
        }
        if (Validators.parsePastOrToday(dateField.getText()) == null) {
            return "Please enter a valid date in yyyy-MM-dd format. Future dates are not allowed.";
        }
        if (Validators.isBlank(nameField.getText())) {
            return "Please enter your full name.";
        }
        if (!Validators.isValidRegistrationNo(registrationField.getText())) {
            return "Please enter a valid registration number, for example SP22-BCS-041.";
        }
        if (!Validators.isValidPhone(phoneField.getText())) {
            return "Please enter a valid Pakistani mobile number, for example 0300-1234567.";
        }
        if (!Validators.isValidEmail(emailField.getText())) {
            return "Please enter a valid email address.";
        }
        return null;
    }

    /** Shows the form. Returns the saved item, or null if cancelled. */
    public Item showAndGetItem() {
        setVisible(true);
        return savedItem;
    }
}
