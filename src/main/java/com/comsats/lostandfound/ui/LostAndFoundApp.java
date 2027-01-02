package com.comsats.lostandfound.ui;

import com.comsats.lostandfound.model.Claim;
import com.comsats.lostandfound.model.ClaimStatus;
import com.comsats.lostandfound.model.Item;
import com.comsats.lostandfound.model.ItemStatus;
import com.comsats.lostandfound.model.ItemType;
import com.comsats.lostandfound.service.LostAndFoundService;
import com.comsats.lostandfound.service.MatchResult;
import com.comsats.lostandfound.util.Validators;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Main window: dashboard, item reports, claims, reports and about pages.
 * All data work is delegated to {@link LostAndFoundService}; this class only
 * draws screens and reacts to clicks.
 */
public class LostAndFoundApp extends JFrame {

    private final LostAndFoundService service;
    private final Role role;

    private final JTabbedPane tabs = new JTabbedPane();

    // Dashboard widgets that need refreshing
    private final JLabel totalValue = statValue();
    private final JLabel lostValue = statValue();
    private final JLabel foundValue = statValue();
    private final JLabel returnedValue = statValue();
    private final JLabel pendingClaimsValue = statValue();
    private final JLabel recoveryValue = statValue();
    private final JPanel categoryPanel = new JPanel();
    private final DefaultTableModel recentModel = tableModel(
            new String[]{"ID", "Type", "Item", "Location", "Campus", "Date", "Status"});

    // Items tab
    private final JTextField itemSearch = Theme.textField(22);
    private final JComboBox<String> typeFilter = filterBox("All", "Lost", "Found");
    private final JComboBox<String> statusFilter = filterBox("All", "Open", "Claim Pending", "Returned", "Closed");
    private final JComboBox<String> categoryFilter = filterBox(withAll(LostAndFoundService.CATEGORIES));
    private final JComboBox<String> campusFilter = filterBox(withAll(LostAndFoundService.CAMPUSES));
    private final DefaultTableModel itemModel = tableModel(
            new String[]{"ID", "Type", "Item", "Category", "Location", "Campus", "Date", "Status"});
    private final JTable itemTable = new JTable(itemModel);
    private final JTextArea itemDetail = detailArea();
    private List<Item> visibleItems = new ArrayList<>();

    // Claims tab
    private final JTextField claimSearch = Theme.textField(22);
    private final JComboBox<String> claimStatusFilter = filterBox("All", "Pending", "Approved", "Rejected");
    private final DefaultTableModel claimModel = tableModel(
            new String[]{"Claim ID", "Item ID", "Item", "Claimant", "Registration No.", "Date", "Status"});
    private final JTable claimTable = new JTable(claimModel);
    private final JTextArea claimDetail = detailArea();
    private List<Claim> visibleClaims = new ArrayList<>();

    // Reports tab
    private final JTextArea reportArea = detailArea();

    public LostAndFoundApp(LostAndFoundService service, Role role) {
        super("COMSATS University Islamabad - Lost and Found Management System");
        this.service = service;
        this.role = role;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 760));
        setSize(1280, 840);
        setLocationRelativeTo(null);
        if (ComsatsLogo.windowIcon() != null) {
            setIconImage(ComsatsLogo.windowIcon());
        }

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.add(buildHeader(), BorderLayout.NORTH);

        tabs.setFont(Theme.BODY_BOLD);
        tabs.setBackground(Theme.BACKGROUND);
        tabs.addTab("Dashboard", buildDashboard());
        tabs.addTab("Lost & Found Items", buildItemsTab());
        tabs.addTab("Claims", buildClaimsTab());
        tabs.addTab("Reports", buildReportsTab());
        tabs.addTab("About COMSATS", buildAboutTab());
        root.add(tabs, BorderLayout.CENTER);

        JLabel footer = new JLabel("COMSATS University Islamabad  •  Park Road, Tarlai Kalan, Islamabad  •  "
                + "Lost and Found Desk  •  Signed in as " + role.label());
        footer.setFont(Theme.SMALL);
        footer.setForeground(Theme.MUTED);
        footer.setHorizontalAlignment(SwingConstants.CENTER);
        footer.setBorder(BorderFactory.createEmptyBorder(8, 0, 10, 0));
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        refreshAll();
    }

    /** Opens a tab by index (0 Dashboard, 1 Items, 2 Claims, 3 Reports, 4 About). */
    public void showTab(int index) {
        tabs.setSelectedIndex(index);
    }

    // ------------------------------------------------------------------- header

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 22, 12, 22)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        left.setBackground(Color.WHITE);
        left.add(ComsatsLogo.label(72));

        JPanel titles = new JPanel();
        titles.setBackground(Color.WHITE);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel university = new JLabel("COMSATS University Islamabad");
        university.setFont(Theme.HEADING);
        university.setForeground(Theme.PURPLE);
        JLabel title = new JLabel("Lost and Found Management System");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.TEXT);
        JLabel subtitle = new JLabel("Helping students recover lost belongings across all COMSATS campuses");
        subtitle.setFont(Theme.BODY);
        subtitle.setForeground(Theme.MUTED);
        titles.add(university);
        titles.add(title);
        titles.add(subtitle);
        left.add(titles);
        header.add(left, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 18));
        actions.setBackground(Color.WHITE);
        JButton reportLost = Theme.secondaryButton("Report Lost Item");
        JButton reportFound = Theme.primaryButton("Report Found Item");
        reportLost.addActionListener(e -> openItemForm(ItemType.LOST, null));
        reportFound.addActionListener(e -> openItemForm(ItemType.FOUND, null));
        actions.add(reportLost);
        actions.add(reportFound);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    // ---------------------------------------------------------------- dashboard

    private JPanel buildDashboard() {
        JPanel page = pagePanel();

        JPanel stats = new JPanel(new GridLayout(1, 6, 14, 0));
        stats.setBackground(Theme.BACKGROUND);
        stats.add(statCard("TOTAL REPORTS", totalValue, Theme.PURPLE));
        stats.add(statCard("LOST ITEMS", lostValue, Theme.RED));
        stats.add(statCard("FOUND ITEMS", foundValue, Theme.BLUE));
        stats.add(statCard("RETURNED", returnedValue, Theme.GREEN));
        stats.add(statCard("PENDING CLAIMS", pendingClaimsValue, Theme.AMBER));
        stats.add(statCard("RECOVERY RATE", recoveryValue, Theme.PURPLE));
        page.add(stats, BorderLayout.NORTH);

        JPanel middle = new JPanel(new BorderLayout(14, 0));
        middle.setBackground(Theme.BACKGROUND);
        middle.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        Theme.CardPanel recentCard = new Theme.CardPanel();
        recentCard.setLayout(new BorderLayout(0, 10));
        recentCard.setBorder(Theme.cardBorder());
        JLabel recentHeading = new JLabel("Recent reports");
        recentHeading.setFont(Theme.HEADING);
        recentHeading.setForeground(Theme.TEXT);
        recentCard.add(recentHeading, BorderLayout.NORTH);
        JTable recentTable = new JTable(recentModel);
        Theme.styleTable(recentTable);
        colourTypeAndStatus(recentTable, 1, 6);
        setColumnWidths(recentTable, 92, 68, 215, 155, 98, 98, 118);
        recentCard.add(new JScrollPane(recentTable), BorderLayout.CENTER);
        middle.add(recentCard, BorderLayout.CENTER);

        Theme.CardPanel sideCard = new Theme.CardPanel();
        sideCard.setLayout(new BorderLayout(0, 10));
        sideCard.setBorder(Theme.cardBorder());
        sideCard.setPreferredSize(new Dimension(330, 0));
        JLabel categoryHeading = new JLabel("Reports by category");
        categoryHeading.setFont(Theme.HEADING);
        categoryHeading.setForeground(Theme.TEXT);
        sideCard.add(categoryHeading, BorderLayout.NORTH);
        categoryPanel.setBackground(Color.WHITE);
        categoryPanel.setLayout(new BoxLayout(categoryPanel, BoxLayout.Y_AXIS));
        sideCard.add(categoryPanel, BorderLayout.CENTER);

        JLabel howItWorks = new JLabel("<html><b>How it works</b><br>"
                + "1. Report the item you lost or found.<br>"
                + "2. Search the list and check smart matches.<br>"
                + "3. Claim with a private identifying detail.<br>"
                + "4. The desk verifies and hands it over.</html>");
        howItWorks.setFont(Theme.BODY);
        howItWorks.setForeground(Theme.MUTED);
        sideCard.add(howItWorks, BorderLayout.SOUTH);
        middle.add(sideCard, BorderLayout.EAST);

        page.add(middle, BorderLayout.CENTER);
        return page;
    }

    private JLabel statValue() {
        JLabel label = new JLabel("0");
        label.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 30));
        return label;
    }

    private JPanel statCard(String caption, JLabel value, Color accent) {
        Theme.CardPanel card = new Theme.CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));
        JLabel captionLabel = new JLabel(caption);
        captionLabel.setFont(Theme.SMALL_BOLD);
        captionLabel.setForeground(Theme.MUTED);
        value.setForeground(Theme.TEXT);
        card.add(captionLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(value);
        return card;
    }

    // -------------------------------------------------------------------- items

    private JPanel buildItemsTab() {
        JPanel page = pagePanel();

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        filters.setBackground(Theme.BACKGROUND);
        itemSearch.putClientProperty("JTextField.placeholderText", "Search title, ID, place, name...");
        filters.add(Theme.label("SEARCH"));
        filters.add(itemSearch);
        filters.add(Theme.label("TYPE"));
        filters.add(typeFilter);
        filters.add(Theme.label("STATUS"));
        filters.add(statusFilter);
        filters.add(Theme.label("CATEGORY"));
        filters.add(categoryFilter);
        filters.add(Theme.label("CAMPUS"));
        filters.add(campusFilter);
        page.add(filters, BorderLayout.NORTH);

        Theme.styleTable(itemTable);
        colourTypeAndStatus(itemTable, 1, 7);
        itemTable.setAutoCreateRowSorter(true);
        itemTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedItemDetail();
            }
        });
        setColumnWidths(itemTable, 88, 74, 192, 132, 142, 92, 92, 130);

        Theme.CardPanel detailCard = new Theme.CardPanel();
        detailCard.setLayout(new BorderLayout(0, 10));
        detailCard.setBorder(Theme.cardBorder());
        JLabel detailHeading = new JLabel("Item details");
        detailHeading.setFont(Theme.HEADING);
        detailCard.add(detailHeading, BorderLayout.NORTH);
        detailCard.add(new JScrollPane(itemDetail), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(itemTable), detailCard);
        split.setDividerLocation(955);
        split.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        split.setBackground(Theme.BACKGROUND);
        page.add(split, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        actions.setBackground(Theme.BACKGROUND);
        JButton claim = Theme.primaryButton("Claim This Item");
        JButton matches = Theme.secondaryButton("Find Smart Matches");
        JButton edit = Theme.secondaryButton("Edit");
        JButton returned = Theme.secondaryButton("Mark Returned");
        JButton close = Theme.secondaryButton("Close Report");
        JButton delete = Theme.secondaryButton("Delete");
        JButton export = Theme.secondaryButton("Export Filtered CSV");

        claim.addActionListener(e -> claimSelected());
        matches.addActionListener(e -> showMatches());
        edit.addActionListener(e -> {
            Item item = selectedItem();
            if (item != null) {
                openItemForm(item.getType(), item);
            }
        });
        returned.addActionListener(e -> adminChangeStatus(ItemStatus.RETURNED));
        close.addActionListener(e -> adminChangeStatus(ItemStatus.CLOSED));
        delete.addActionListener(e -> deleteSelected());
        export.addActionListener(e -> exportItems());

        actions.add(claim);
        actions.add(matches);
        actions.add(edit);
        actions.add(returned);
        actions.add(close);
        actions.add(delete);
        actions.add(export);
        if (!role.isAdmin()) {
            edit.setEnabled(false);
            returned.setEnabled(false);
            close.setEnabled(false);
            delete.setEnabled(false);
            export.setEnabled(false);
            JLabel note = new JLabel("Administrator login is required to edit, return, close, delete or export reports.");
            note.setFont(Theme.SMALL);
            note.setForeground(Theme.MUTED);
            actions.add(note);
        }
        page.add(actions, BorderLayout.SOUTH);

        DocumentListener searchListener = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshItems(); }
            public void removeUpdate(DocumentEvent e) { refreshItems(); }
            public void changedUpdate(DocumentEvent e) { refreshItems(); }
        };
        itemSearch.getDocument().addDocumentListener(searchListener);
        typeFilter.addActionListener(e -> refreshItems());
        statusFilter.addActionListener(e -> refreshItems());
        categoryFilter.addActionListener(e -> refreshItems());
        campusFilter.addActionListener(e -> refreshItems());
        return page;
    }

    // ------------------------------------------------------------------- claims

    private JPanel buildClaimsTab() {
        JPanel page = pagePanel();

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        filters.setBackground(Theme.BACKGROUND);
        filters.add(Theme.label("SEARCH"));
        filters.add(claimSearch);
        filters.add(Theme.label("STATUS"));
        filters.add(claimStatusFilter);
        JLabel note = new JLabel("Approving a claim marks the item returned and rejects other pending claims on it.");
        note.setFont(Theme.SMALL);
        note.setForeground(Theme.MUTED);
        filters.add(note);
        page.add(filters, BorderLayout.NORTH);

        Theme.styleTable(claimTable);
        colourTypeAndStatus(claimTable, -1, 6);
        claimTable.setAutoCreateRowSorter(true);
        claimTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedClaimDetail();
            }
        });
        setColumnWidths(claimTable, 92, 92, 220, 180, 145, 92, 105);

        Theme.CardPanel detailCard = new Theme.CardPanel();
        detailCard.setLayout(new BorderLayout(0, 10));
        detailCard.setBorder(Theme.cardBorder());
        JLabel detailHeading = new JLabel("Claim details");
        detailHeading.setFont(Theme.HEADING);
        detailCard.add(detailHeading, BorderLayout.NORTH);
        detailCard.add(new JScrollPane(claimDetail), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(claimTable), detailCard);
        split.setDividerLocation(955);
        split.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        split.setBackground(Theme.BACKGROUND);
        page.add(split, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        actions.setBackground(Theme.BACKGROUND);
        JButton approve = Theme.primaryButton("Approve Claim and Return Item");
        JButton reject = Theme.secondaryButton("Reject Claim");
        JButton exportClaims = Theme.secondaryButton("Export Filtered Claims CSV");
        approve.addActionListener(e -> decideSelectedClaim(true));
        reject.addActionListener(e -> decideSelectedClaim(false));
        exportClaims.addActionListener(e -> exportClaims());
        actions.add(approve);
        actions.add(reject);
        actions.add(exportClaims);
        if (!role.isAdmin()) {
            approve.setEnabled(false);
            reject.setEnabled(false);
            exportClaims.setEnabled(false);
            JLabel adminNote = new JLabel("Only the administrator can approve or reject claims.");
            adminNote.setFont(Theme.SMALL);
            adminNote.setForeground(Theme.MUTED);
            actions.add(adminNote);
        }
        page.add(actions, BorderLayout.SOUTH);

        claimSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshClaims(); }
            public void removeUpdate(DocumentEvent e) { refreshClaims(); }
            public void changedUpdate(DocumentEvent e) { refreshClaims(); }
        });
        claimStatusFilter.addActionListener(e -> refreshClaims());
        return page;
    }

    // ------------------------------------------------------------------ reports

    private JPanel buildReportsTab() {
        JPanel page = pagePanel();

        Theme.CardPanel card = new Theme.CardPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(Theme.cardBorder());
        JLabel heading = new JLabel("Administration summary report");
        heading.setFont(Theme.HEADING);
        card.add(heading, BorderLayout.NORTH);
        reportArea.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 14));
        card.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        page.add(card, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        actions.setBackground(Theme.BACKGROUND);
        JButton refresh = Theme.secondaryButton("Refresh Report");
        JButton saveReport = Theme.primaryButton("Save Report as Text File");
        JButton exportAll = Theme.secondaryButton("Export All Items as CSV");
        refresh.addActionListener(e -> refreshReport());
        saveReport.addActionListener(e -> saveTextReport());
        exportAll.addActionListener(e -> {
            visibleItems = service.getItems();
            exportItems();
            refreshItems();
        });
        if (!role.isAdmin()) {
            exportAll.setEnabled(false);
        }
        actions.add(refresh);
        actions.add(saveReport);
        actions.add(exportAll);
        page.add(actions, BorderLayout.SOUTH);
        return page;
    }

    // -------------------------------------------------------------------- about

    private JPanel buildAboutTab() {
        JPanel page = pagePanel();

        Theme.CardPanel card = new Theme.CardPanel();
        card.setLayout(new BorderLayout(24, 0));
        card.setBorder(Theme.cardBorder());

        JPanel left = new JPanel();
        left.setBackground(Color.WHITE);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel logo = ComsatsLogo.label(190);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        left.add(logo);
        left.add(Box.createVerticalStrut(14));
        JLabel name = new JLabel("<html><center><b>COMSATS University Islamabad</b><br>"
                + "Park Road, Tarlai Kalan, Islamabad, Pakistan<br>"
                + "www.comsats.edu.pk</center></html>");
        name.setFont(Theme.BODY);
        name.setForeground(Theme.MUTED);
        name.setAlignmentX(Component.CENTER_ALIGNMENT);
        left.add(name);
        card.add(left, BorderLayout.WEST);

        JTextArea about = detailArea();
        about.setText("""
                ABOUT THE UNIVERSITY
                COMSATS University Islamabad (CUI) is a public university with campuses in
                Islamabad, Lahore, Abbottabad, Wah, Attock, Sahiwal and Vehari, plus a
                Virtual Campus. Its faculties cover Information Science and Technology,
                Engineering, Business Administration, Sciences, Health Sciences, and
                Architecture and Design.

                ABOUT THIS SYSTEM
                Students lose phones, wallets, cards, keys and notes every week, and found
                items usually sit in a drawer with no record. This system gives the
                university one organised lost and found desk:

                - Report a lost or found item with category, colour, place and campus.
                - Search and filter every report instantly.
                - Smart matching scores lost reports against found reports.
                - Claim an item by describing a private identifying detail.
                - The administrator verifies the proof, approves the claim and the
                  item is marked returned. Other claims on it are rejected.
                - Dashboard statistics, category breakdown and exportable reports.
                - Every record is saved in CSV files, with an activity log.

                HOW IT IS BUILT (METHODOLOGY)
                Language        Java (Swing desktop interface, no external libraries)
                Architecture    Model, Service, Storage and UI layers
                Data storage    data/items.csv, data/claims.csv, data/activity.log.txt
                Concepts used   OOP classes and enums, ArrayList, arrays, loops,
                                conditionals, methods, string handling, try-catch
                                exception handling and File I/O
                Matching        Weighted score: category, shared words, colour,
                                location, campus and date closeness

                DEVELOPER
                Muhammad Naseer
                GitHub: github.com/solohackerzorg

                ADMINISTRATOR LOGIN FOR TESTING
                Username: admin      Password: admin123
                """);
        about.setCaretPosition(0);
        card.add(new JScrollPane(about), BorderLayout.CENTER);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    // ------------------------------------------------------------------ actions

    private void openItemForm(ItemType type, Item editing) {
        ItemFormDialog dialog = new ItemFormDialog(this, service, type, editing);
        Item saved = dialog.showAndGetItem();
        if (saved != null) {
            refreshAll();
            tabs.setSelectedIndex(1);
            selectItemRow(saved.getId());
            if (editing == null) {
                List<MatchResult> matches = service.findMatches(saved);
                String message = "Report " + saved.getId() + " has been saved.";
                if (!matches.isEmpty()) {
                    message += "\n\nGood news: " + matches.size()
                            + " possible match(es) already exist.\nBest match: "
                            + matches.get(0).item().getId() + " - "
                            + matches.get(0).item().getTitle()
                            + " (" + matches.get(0).score() + "% match).";
                }
                JOptionPane.showMessageDialog(this, message, "Report saved",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    private void claimSelected() {
        Item item = selectedItem();
        if (item == null) {
            warn("Please select an item first.");
            return;
        }
        if (item.getType() != ItemType.FOUND) {
            warn("Claims are filed on found items. Select a found item, or use "
                    + "\"Find Smart Matches\" on your lost report to see possible matches.");
            return;
        }
        if (item.getStatus() == ItemStatus.RETURNED || item.getStatus() == ItemStatus.CLOSED) {
            warn("This item is already " + item.getStatus().label().toLowerCase()
                    + " and cannot be claimed.");
            return;
        }
        ClaimDialog dialog = new ClaimDialog(this, service, item);
        Claim claim = dialog.showAndGetClaim();
        if (claim != null) {
            refreshAll();
            tabs.setSelectedIndex(2);
            JOptionPane.showMessageDialog(this,
                    "Claim " + claim.getId() + " has been submitted.\n"
                            + "The lost and found desk will verify your proof and contact you.",
                    "Claim submitted", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void showMatches() {
        Item item = selectedItem();
        if (item == null) {
            warn("Please select an item first.");
            return;
        }
        List<MatchResult> matches = service.findMatches(item);
        if (matches.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No strong matches found yet for " + item.getId() + ".\n"
                            + "New reports are checked automatically, so please check again later.",
                    "Smart matches", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder text = new StringBuilder();
        text.append("Possible matches for ").append(item.getId()).append(" - ")
                .append(item.getTitle()).append("\n\n");
        for (MatchResult match : matches) {
            Item candidate = match.item();
            text.append(match.score()).append("%  ").append(candidate.getId())
                    .append("  ").append(candidate.getTitle()).append('\n')
                    .append("      ").append(candidate.getLocation()).append(", ")
                    .append(candidate.getCampus()).append(" Campus  •  ")
                    .append(candidate.getDate().format(Validators.DATE_FORMAT))
                    .append("  •  ").append(candidate.getStatus().label()).append('\n')
                    .append("      Why: ").append(match.reasonText()).append("\n\n");
        }
        JTextArea area = detailArea();
        area.setText(text.toString());
        area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(640, 420));
        JOptionPane.showMessageDialog(this, scroll, "Smart matches", JOptionPane.PLAIN_MESSAGE);
    }

    private void adminChangeStatus(ItemStatus status) {
        Item item = selectedItem();
        if (item == null) {
            warn("Please select an item first.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Mark " + item.getId() + " - " + item.getTitle() + " as "
                        + status.label().toLowerCase() + "?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            service.changeStatus(item, status);
            refreshAll();
            selectItemRow(item.getId());
        }
    }

    private void deleteSelected() {
        Item item = selectedItem();
        if (item == null) {
            warn("Please select an item first.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete report " + item.getId() + " - " + item.getTitle()
                        + " and its claims? This cannot be undone.",
                "Delete report", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            service.deleteItem(item.getId());
            refreshAll();
        }
    }

    private void decideSelectedClaim(boolean approved) {
        Claim claim = selectedClaim();
        if (claim == null) {
            warn("Please select a claim first.");
            return;
        }
        if (claim.getStatus() != ClaimStatus.PENDING) {
            warn("This claim has already been " + claim.getStatus().label().toLowerCase() + ".");
            return;
        }
        Item item = service.findItem(claim.getItemId());
        if (approved && item == null) {
            warn("The item for this claim no longer exists, so there is nothing "
                    + "to hand over. Reject the claim to close it.");
            return;
        }
        if (approved && item != null && (item.getStatus() == ItemStatus.RETURNED
                || item.getStatus() == ItemStatus.CLOSED)) {
            warn("This item is already " + item.getStatus().label().toLowerCase()
                    + ", so the claim cannot be approved. Reject it to close the claim.");
            return;
        }
        String itemName = item == null ? claim.getItemId() : item.getTitle();
        int answer = JOptionPane.showConfirmDialog(this,
                (approved
                        ? "Approve claim " + claim.getId() + " and hand \"" + itemName
                                + "\" to " + claim.getClaimantName() + "?"
                        : "Reject claim " + claim.getId() + " by " + claim.getClaimantName() + "?"),
                "Confirm decision", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            service.decideClaim(claim, approved);
            refreshAll();
        }
    }

    private void exportItems() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("lost-and-found-items.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            service.exportItemsCsv(visibleItems, chooser.getSelectedFile().toPath());
            JOptionPane.showMessageDialog(this,
                    visibleItems.size() + " item(s) exported to\n"
                            + chooser.getSelectedFile().getAbsolutePath(),
                    "Export complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            warn("Could not export the file: " + ex.getMessage());
        }
    }

    private void exportClaims() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("lost-and-found-claims.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            service.exportClaimsCsv(visibleClaims, chooser.getSelectedFile().toPath());
            JOptionPane.showMessageDialog(this,
                    visibleClaims.size() + " claim(s) exported to\n"
                            + chooser.getSelectedFile().getAbsolutePath(),
                    "Export complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            warn("Could not export the file: " + ex.getMessage());
        }
    }

    private void saveTextReport() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("lost-and-found-report.txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Files.writeString(chooser.getSelectedFile().toPath(),
                    service.buildSummaryReport(), StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this,
                    "Report saved to\n" + chooser.getSelectedFile().getAbsolutePath(),
                    "Report saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            warn("Could not save the report: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ refresh

    public void refreshAll() {
        refreshDashboard();
        refreshItems();
        refreshClaims();
        refreshReport();
    }

    private void refreshDashboard() {
        totalValue.setText(String.valueOf(service.getItems().size()));
        lostValue.setText(String.valueOf(service.countItems(ItemType.LOST, null)));
        foundValue.setText(String.valueOf(service.countItems(ItemType.FOUND, null)));
        returnedValue.setText(String.valueOf(service.countItems(null, ItemStatus.RETURNED)));
        pendingClaimsValue.setText(String.valueOf(service.countClaims(ClaimStatus.PENDING)));
        recoveryValue.setText(service.recoveryRatePercent() + "%");

        recentModel.setRowCount(0);
        List<Item> recent = service.searchItems("", "All", "All", "All", "All");
        for (int i = 0; i < Math.min(8, recent.size()); i++) {
            Item item = recent.get(i);
            recentModel.addRow(new Object[]{item.getId(), item.getType().label(), item.getTitle(),
                    item.getLocation(), item.getCampus(),
                    item.getDate().format(Validators.DATE_FORMAT), item.getStatus().label()});
        }

        categoryPanel.removeAll();
        Map<String, Integer> counts = service.countByCategory();
        int max = 1;
        for (int count : counts.values()) {
            max = Math.max(max, count);
        }
        for (String category : LostAndFoundService.CATEGORIES) {
            int count = counts.getOrDefault(category, 0);
            if (count == 0) {
                continue;
            }
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setBackground(Color.WHITE);
            row.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
            JLabel label = new JLabel(category);
            label.setFont(Theme.SMALL);
            label.setPreferredSize(new Dimension(150, 18));
            row.add(label, BorderLayout.WEST);

            JPanel barTrack = new JPanel(new BorderLayout());
            barTrack.setBackground(Theme.BLUE_LIGHT);
            JPanel bar = new JPanel();
            bar.setBackground(Theme.BLUE);
            bar.setPreferredSize(new Dimension(Math.max(8, 110 * count / max), 12));
            barTrack.add(bar, BorderLayout.WEST);
            row.add(barTrack, BorderLayout.CENTER);

            JLabel countLabel = new JLabel(String.valueOf(count));
            countLabel.setFont(Theme.SMALL_BOLD);
            row.add(countLabel, BorderLayout.EAST);
            categoryPanel.add(row);
        }
        categoryPanel.revalidate();
        categoryPanel.repaint();
    }

    private void refreshItems() {
        String selectedId = selectedItem() == null ? null : selectedItem().getId();
        visibleItems = service.searchItems(itemSearch.getText(),
                (String) typeFilter.getSelectedItem(), (String) statusFilter.getSelectedItem(),
                (String) categoryFilter.getSelectedItem(), (String) campusFilter.getSelectedItem(),
                role.isAdmin());
        itemModel.setRowCount(0);
        for (Item item : visibleItems) {
            itemModel.addRow(new Object[]{item.getId(), item.getType().label(), item.getTitle(),
                    item.getCategory(), item.getLocation(), item.getCampus(),
                    item.getDate().format(Validators.DATE_FORMAT), item.getStatus().label()});
        }
        if (selectedId != null) {
            selectItemRow(selectedId);
        } else if (itemModel.getRowCount() > 0) {
            itemTable.setRowSelectionInterval(0, 0);
        }
        showSelectedItemDetail();
    }

    private void refreshClaims() {
        visibleClaims = service.searchClaims(claimSearch.getText(),
                (String) claimStatusFilter.getSelectedItem(), role.isAdmin());
        claimModel.setRowCount(0);
        for (Claim claim : visibleClaims) {
            Item item = service.findItem(claim.getItemId());
            claimModel.addRow(new Object[]{claim.getId(), claim.getItemId(),
                    item == null ? "(deleted item)" : item.getTitle(), claim.getClaimantName(),
                    role.isAdmin() ? claim.getRegistrationNo() : "Admin only",
                    claim.getDate().format(Validators.DATE_FORMAT), claim.getStatus().label()});
        }
        if (claimModel.getRowCount() > 0 && claimTable.getSelectedRow() < 0) {
            claimTable.setRowSelectionInterval(0, 0);
        }
        showSelectedClaimDetail();
    }

    private void refreshReport() {
        reportArea.setText(service.buildSummaryReport());
        reportArea.setCaretPosition(0);
    }

    // ------------------------------------------------------------------ helpers

    private Item selectedItem() {
        int row = itemTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        String id = (String) itemModel.getValueAt(itemTable.convertRowIndexToModel(row), 0);
        return service.findItem(id);
    }

    private Claim selectedClaim() {
        int row = claimTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        String id = (String) claimModel.getValueAt(claimTable.convertRowIndexToModel(row), 0);
        return service.findClaim(id);
    }

    private void selectItemRow(String id) {
        for (int row = 0; row < itemModel.getRowCount(); row++) {
            if (id.equals(itemModel.getValueAt(row, 0))) {
                int viewRow = itemTable.convertRowIndexToView(row);
                itemTable.setRowSelectionInterval(viewRow, viewRow);
                return;
            }
        }
    }

    private void showSelectedItemDetail() {
        Item item = selectedItem();
        if (item == null) {
            itemDetail.setText("Select a report from the table to see full details,\n"
                    + "contact information and possible matches.");
            return;
        }
        List<MatchResult> matches = service.findMatches(item);
        StringBuilder text = new StringBuilder();
        text.append(item.getTitle()).append("\n")
                .append(item.getId()).append("  •  ").append(item.getType().label())
                .append("  •  ").append(item.getStatus().label()).append("\n\n")
                .append("Category: ").append(item.getCategory()).append('\n')
                .append("Colour: ").append(blank(item.getColour())).append('\n')
                .append("Brand: ").append(blank(item.getBrand())).append('\n')
                .append("Location: ").append(item.getLocation()).append('\n')
                .append("Campus: ").append(item.getCampus()).append('\n')
                .append("Date: ").append(item.getDate().format(Validators.DATE_FORMAT)).append("\n\n")
                .append("Description\n").append(item.getDescription()).append("\n\n");
        if (role.isAdmin()) {
            text.append("Reported by\n")
                    .append(item.getReporterName()).append("  (")
                    .append(item.getRegistrationNo()).append(")\n")
                    .append(item.getPhone()).append('\n')
                    .append(item.getEmail()).append("\n\n");
        } else {
            text.append("Reported by\n")
                    .append("Contact details are visible to the administrator only.\n\n");
        }
        if (matches.isEmpty()) {
            text.append("Smart matches: none yet.");
        } else {
            text.append("Smart matches: ").append(matches.size())
                    .append(" possible. Best is ").append(matches.get(0).item().getId())
                    .append(" (").append(matches.get(0).score()).append("%).");
        }
        itemDetail.setText(text.toString());
        itemDetail.setCaretPosition(0);
    }

    private void showSelectedClaimDetail() {
        Claim claim = selectedClaim();
        if (claim == null) {
            claimDetail.setText("Select a claim to read the claimant's proof of ownership.\n\n"
                    + "The administrator compares the proof with the real item before approving.");
            return;
        }
        Item item = service.findItem(claim.getItemId());
        StringBuilder text = new StringBuilder();
        text.append("Claim ").append(claim.getId()).append("  •  ")
                .append(claim.getStatus().label()).append("\n\n")
                .append("Item: ").append(claim.getItemId());
        if (item != null) {
            text.append(" - ").append(item.getTitle())
                    .append("\nItem status: ").append(item.getStatus().label());
        }
        text.append("\nClaimant: ").append(claim.getClaimantName())
                .append("\nClaim date: ").append(claim.getDate().format(Validators.DATE_FORMAT));
        if (role.isAdmin()) {
            text.append("\nRegistration: ").append(claim.getRegistrationNo())
                    .append("\nPhone: ").append(claim.getPhone())
                    .append("\nEmail: ").append(claim.getEmail())
                    .append("\n\nProof of ownership\n").append(claim.getProof());
        } else {
            text.append("\n\nProof of ownership\n")
                    .append("Visible to the administrator only, so no one can copy "
                            + "another claimant's proof.");
        }
        claimDetail.setText(text.toString());
        claimDetail.setCaretPosition(0);
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Lost and Found Desk",
                JOptionPane.WARNING_MESSAGE);
    }

    private String blank(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private JPanel pagePanel() {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(16, 18, 6, 18));
        return page;
    }

    private JTextArea detailArea() {
        JTextArea area = new JTextArea();
        area.setFont(Theme.BODY);
        area.setForeground(Theme.TEXT);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        return area;
    }

    private DefaultTableModel tableModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JComboBox<String> filterBox(String... values) {
        JComboBox<String> box = new JComboBox<>(values);
        box.setFont(Theme.BODY);
        box.setBackground(Color.WHITE);
        return box;
    }

    private String[] withAll(String[] values) {
        String[] result = new String[values.length + 1];
        result[0] = "All";
        System.arraycopy(values, 0, result, 1, values.length);
        return result;
    }

    private void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    /** Colours the Type and Status columns so the table scans quickly. */
    private void colourTypeAndStatus(JTable table, int typeColumn, int statusColumn) {
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                Component cell = super.getTableCellRendererComponent(
                        t, value, selected, focused, row, column);
                String text = value == null ? "" : value.toString();
                cell.setFont(Theme.BODY_BOLD);
                if (!selected) {
                    cell.setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFD));
                }
                switch (text) {
                    case "Lost", "Rejected" -> cell.setForeground(Theme.RED);
                    case "Found", "Open" -> cell.setForeground(Theme.BLUE);
                    case "Returned", "Approved" -> cell.setForeground(Theme.GREEN);
                    case "Claim Pending", "Pending" -> cell.setForeground(Theme.AMBER);
                    default -> cell.setForeground(Theme.MUTED);
                }
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return cell;
            }
        };
        if (typeColumn >= 0) {
            table.getColumnModel().getColumn(typeColumn).setCellRenderer(renderer);
        }
        if (statusColumn >= 0) {
            table.getColumnModel().getColumn(statusColumn).setCellRenderer(renderer);
        }
    }
}
