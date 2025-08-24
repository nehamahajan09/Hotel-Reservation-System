package hotelapp;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumnModel;
import java.awt.*;

public class UIUtils {
    private static boolean dark = false;

    public static void installRoundedLook() {
        UIManager.put("Button.arc", 16);
        UIManager.put("Component.arc", 16);
        UIManager.put("TextComponent.arc", 16);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2,2,2,2));
    }

    public static void applyAppFont() {
        var f = new Font("Segoe UI", Font.PLAIN, 14);
        UIManager.getLookAndFeelDefaults().forEach((k,v)->{
            if (v instanceof Font) UIManager.put(k, f);
        });
    }

    public static void toggleTheme() {
        dark = !dark;
        Color bg = dark ? new Color(30,30,35) : Color.white;
        Color fg = dark ? new Color(230,230,235) : Color.black;
        UIManager.put("Panel.background", bg);
        UIManager.put("Table.background", dark ? new Color(40,40,45) : Color.white);
        UIManager.put("Table.foreground", fg);
        UIManager.put("Table.selectionBackground", dark ? new Color(70,90,150) : new Color(200,220,255));
        UIManager.put("Label.foreground", fg);
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 20f));
        return l;
    }

    public static JLabel badge(String t) {
        JLabel l = new JLabel(t);
        l.setOpaque(true);
        l.setBackground(new Color(58, 136, 255));
        l.setForeground(Color.white);
        l.setBorder(new EmptyBorder(2,8,2,8));
        l.setFont(l.getFont().deriveFont(Font.BOLD));
        return l;
    }

    public static JButton button(String text, AbstractAction action) {
        JButton b = new JButton(text);
        b.addActionListener(action);
        makePretty(b, false);
        return b;
    }

    public static JButton button(String text, java.awt.event.ActionListener l) {
        JButton b = new JButton(text); b.addActionListener(l); makePretty(b, false); return b;
    }

    public static JButton buttonPrimary(String text, java.awt.event.ActionListener l) {
        JButton b = new JButton(text); b.addActionListener(l); makePretty(b, true); return b;
    }

    private static void makePretty(JButton b, boolean primary) {
        b.setUI(new BasicButtonUI());
        b.setBorder(new EmptyBorder(8,14,8,14));
        b.setFocusPainted(false);
        b.setBackground(primary ? new Color(58, 136, 255) : new Color(240,240,245));
        b.setForeground(primary ? Color.white : Color.black);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primary ? new Color(58,136,255) : new Color(210,210,220)),
                new EmptyBorder(8,14,8,14)));
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(primary ? new Color(48, 120, 240) : new Color(230,230,240)); }
            public void mouseExited(java.awt.event.MouseEvent e) { b.setBackground(primary ? new Color(58,136,255) : new Color(240,240,245)); }
        });
    }

    public static JPanel hbox(int gap, Component... comps) {
        JPanel p = new JPanel(); p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        for (int i=0;i<comps.length;i++){ p.add(comps[i]); if (i<comps.length-1) p.add(Box.createHorizontalStrut(gap)); }
        return p;
    }

    public static JPanel grid(int cols, int elements, int gap, Component... pairs) {
        JPanel p = new JPanel(new GridLayout(elements/cols, cols, gap, gap)); p.setOpaque(false);
        for (Component c : pairs) p.add(c);
        return p;
    }

    public static JLabel label(String t) { return new JLabel(t); }

    public static void fitTable(JTable t) {
        JTableHeader h = t.getTableHeader(); h.setReorderingAllowed(false);
        TableColumnModel m = t.getColumnModel();
        for (int i=0;i<m.getColumnCount();i++){
            int w = 100;
            for (int r=0;r<t.getRowCount();r++){
                Object v = t.getValueAt(r,i);
                if (v!=null) w = Math.max(w, t.getFontMetrics(t.getFont()).stringWidth(String.valueOf(v))+30);
            }
            m.getColumn(i).setPreferredWidth(Math.min(w, 260));
        }
    }

    public static void toast(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Info", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showMultiline(Component parent, String title, String text) {
        JTextArea ta = new JTextArea(text, 12, 40);
        ta.setLineWrap(true); ta.setWrapStyleWord(true); ta.setEditable(false);
        JOptionPane.showMessageDialog(parent, new JScrollPane(ta), title, JOptionPane.INFORMATION_MESSAGE);
    }
}
