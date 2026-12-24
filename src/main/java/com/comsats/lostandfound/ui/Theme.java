package com.comsats.lostandfound.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * One place for colours and fonts, taken from the COMSATS emblem:
 * deep purple ring, university blue centre, clean white surfaces.
 */
public final class Theme {

    public static final Color PURPLE = new Color(0x3B1F6E);
    public static final Color PURPLE_DARK = new Color(0x2A1550);
    public static final Color BLUE = new Color(0x0B5FA5);
    public static final Color BLUE_LIGHT = new Color(0xE8F2FA);
    public static final Color BACKGROUND = new Color(0xF5F5F7);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x1D1D1F);
    public static final Color MUTED = new Color(0x6E6E73);
    public static final Color BORDER = new Color(0xD2D2D7);
    public static final Color GREEN = new Color(0x12805C);
    public static final Color AMBER = new Color(0xB54708);
    public static final Color RED = new Color(0xB42318);

    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 26);
    public static final Font HEADING = new Font("SansSerif", Font.BOLD, 17);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font BODY_BOLD = new Font("SansSerif", Font.BOLD, 14);
    public static final Font SMALL = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font SMALL_BOLD = new Font("SansSerif", Font.BOLD, 12);

    private Theme() {
    }

    public static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BODY_BOLD);
        button.setBackground(PURPLE);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        return button;
    }

    public static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BODY_BOLD);
        button.setBackground(Color.WHITE);
        button.setForeground(PURPLE);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        return button;
    }

    public static JTextField textField(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(BODY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        return field;
    }

    public static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SMALL_BOLD);
        label.setForeground(MUTED);
        return label;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(16, 18, 16, 18));
    }

    /** White rounded-corner panel used for stat cards and sections. */
    public static class CardPanel extends JPanel {
        public CardPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(CARD);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Consistent table look: purple header, zebra rows, comfortable height. */
    public static void styleTable(JTable table) {
        table.setFont(BODY);
        table.setRowHeight(34);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER);
        table.setSelectionBackground(BLUE_LIGHT);
        table.setSelectionForeground(TEXT);
        table.setIntercellSpacing(new Dimension(0, 0));

        JTableHeader header = table.getTableHeader();
        header.setFont(SMALL_BOLD);
        header.setBackground(BACKGROUND);
        header.setForeground(MUTED);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
        header.setReorderingAllowed(false);

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                Component cell = super.getTableCellRendererComponent(
                        t, value, selected, focused, row, column);
                cell.setFont(BODY);
                if (!selected) {
                    cell.setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFD));
                }
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return cell;
            }
        });
    }
}
