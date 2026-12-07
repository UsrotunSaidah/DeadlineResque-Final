package com.deadlinerescue.view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.text.DefaultCaret;

/** Demo sign-in screen styled after the supplied reference. */
public class LoginPanel extends JPanel {
    private static final Color BACKGROUND = new Color(0xF1EADB);
    private static final Color FIELD_BORDER = new Color(0xE5DCCB);
    private static final Color ICON_COLOR = new Color(0x8B806F);
    private static final int FORM_WIDTH = 320;
    private static final char PASSWORD_ECHO_CHAR = '\u2022';

    private static final String VALID_USERNAME = "user";
    private static final String VALID_PASSWORD = "user123";

    private final Consumer<String> loginAction;
    private final PlaceholderTextField usernameField = new PlaceholderTextField("username");
    private final PlaceholderPasswordField passwordField = new PlaceholderPasswordField("Masukkan password");

    public LoginPanel(Consumer<String> loginAction) {
        this.loginAction = loginAction;
        setLayout(new GridBagLayout());
        setBackground(BACKGROUND);
        add(createForm());
    }

    private JPanel createForm() {
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Selamat datang kembali");
        title.setFont(Theme.font(20, Font.BOLD));
        title.setForeground(Theme.TEXT);
        addLeftAligned(form, title);

        form.add(Box.createVerticalStrut(5));
        JLabel subtitle = new JLabel("Masuk untuk melanjutkan tugasmu hari ini.");
        subtitle.setFont(Theme.font(10, Font.PLAIN));
        subtitle.setForeground(Theme.TEXT_MUTED);
        addLeftAligned(form, subtitle);

        form.add(Box.createVerticalStrut(15));
        addLeftAligned(form, fieldLabel("Username"));
        form.add(Box.createVerticalStrut(6));
        RoundedInput usernameInput = new RoundedInput(new LoginIcon(LoginIcon.USER));
        usernameInput.add(usernameField, BorderLayout.CENTER);
        addLeftAligned(form, usernameInput);

        form.add(Box.createVerticalStrut(12));
        addLeftAligned(form, fieldLabel("Password"));
        form.add(Box.createVerticalStrut(6));
        RoundedInput passwordInput = new RoundedInput(new LoginIcon(LoginIcon.LOCK));
        passwordInput.add(passwordField, BorderLayout.CENTER);
        JButton visibilityButton = new JButton(new LoginIcon(LoginIcon.EYE));
        visibilityButton.setToolTipText("Tampilkan atau sembunyikan password");
        visibilityButton.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 2));
        visibilityButton.setContentAreaFilled(false);
        visibilityButton.setFocusPainted(false);
        visibilityButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        visibilityButton.addActionListener(event -> togglePasswordVisibility(visibilityButton));
        passwordInput.add(visibilityButton, BorderLayout.EAST);
        addLeftAligned(form, passwordInput);

        form.add(Box.createVerticalStrut(24));
        ActionButton signIn = new ActionButton("MASUK", Theme.SAGE, Theme.WHITE, false);
        signIn.setFont(Theme.font(12, Font.BOLD));
        signIn.setPreferredSize(new Dimension(FORM_WIDTH, 36));
        signIn.setMaximumSize(new Dimension(FORM_WIDTH, 36));
        signIn.addActionListener(event -> signIn());
        addLeftAligned(form, signIn);
        form.setMaximumSize(new Dimension(FORM_WIDTH, Integer.MAX_VALUE));
        return form;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(10, Font.BOLD));
        label.setForeground(Theme.TEXT);
        return label;
    }

    private void addLeftAligned(JPanel parent, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        parent.add(component);
    }

    private void togglePasswordVisibility(JButton button) {
        char echoChar = passwordField.getEchoChar();
        if (echoChar == 0) {
            passwordField.setEchoChar(PASSWORD_ECHO_CHAR);
            button.setIcon(new LoginIcon(LoginIcon.EYE));
        } else {
            passwordField.setEchoChar((char) 0);
            button.setIcon(new LoginIcon(LoginIcon.EYE_HIDDEN));
        }
        passwordField.repaint();
    }

    
private void signIn() {
    String username = usernameField.getText().trim();
    char[] password = passwordField.getPassword();

    
    if (username.isEmpty() || password.length == 0) {
        JOptionPane.showMessageDialog(
            this,
            "Username dan password wajib diisi!",
            "Login Gagal",
            JOptionPane.WARNING_MESSAGE
        );
        return;
    }

    
    boolean usernameValid = VALID_USERNAME.equals(username);
    boolean passwordValid = java.util.Arrays.equals(
        password,
        VALID_PASSWORD.toCharArray()
    );

    
    java.util.Arrays.fill(password, '\0');

    if (usernameValid && passwordValid) {

        JOptionPane.showMessageDialog(
            this,
            "Login berhasil! Selamat datang di Deadline Rescue.",
            "Login Berhasil",
            JOptionPane.INFORMATION_MESSAGE
        );

        
        loginAction.accept(username);

    } else {

        JOptionPane.showMessageDialog(
            this,
            "Username atau password salah!\nSilakan coba kembali.",
            "Login Gagal",
            JOptionPane.ERROR_MESSAGE
        );

        passwordField.setText("");
    }
}


    private static final class RoundedInput extends JPanel {
        RoundedInput(LoginIcon icon) {
            setOpaque(false);
            setLayout(new BorderLayout(8, 0));
            setBorder(new EmptyBorder(0, 11, 0, 9));
            setPreferredSize(new Dimension(FORM_WIDTH, 36));
            setMaximumSize(new Dimension(FORM_WIDTH, 36));
            JLabel iconLabel = new JLabel(icon);
            add(iconLabel, BorderLayout.WEST);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.setColor(FIELD_BORDER);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class PlaceholderTextField extends JTextField {
        private final String placeholder;

        PlaceholderTextField(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            setFont(Theme.font(10, Font.PLAIN));
            setForeground(Theme.TEXT);
            setCaret(new HiddenCaret());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty()) {
                paintPlaceholder(graphics, placeholder, getHeight(), 6);
            }
        }
    }

    private static final class PlaceholderPasswordField extends JPasswordField {
        private final String placeholder;

        PlaceholderPasswordField(String placeholder) {
            this.placeholder = placeholder;
            setEchoChar(PASSWORD_ECHO_CHAR);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            setFont(Theme.font(10, Font.PLAIN));
            setForeground(Theme.TEXT);
            setCaret(new HiddenCaret());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getPassword().length == 0) {
                paintPlaceholder(graphics, placeholder, getHeight(), 6);
            }
        }
    }

    private static void paintPlaceholder(Graphics graphics, String text, int height, int leftInset) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setColor(new Color(0x81796D));
        g.setFont(Theme.font(10, Font.PLAIN));
        int y = (height + g.getFontMetrics().getAscent()
                - g.getFontMetrics().getDescent()) / 2;
        g.drawString(text, leftInset, y);
        g.dispose();
    }

    private static final class HiddenCaret extends DefaultCaret {
        @Override
        public void paint(Graphics graphics) {
        }
    }

    private static final class LoginIcon implements javax.swing.Icon {
        private static final int USER = 0;
        private static final int LOCK = 1;
        private static final int EYE = 2;
        private static final int EYE_HIDDEN = 3;
        private final int type;

        LoginIcon(int type) {
            this.type = type;
        }

        @Override
        public int getIconWidth() {
            return 15;
        }

        @Override
        public int getIconHeight() {
            return 15;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(ICON_COLOR);
            g.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (type == USER) {
                g.draw(new Ellipse2D.Double(5, 1, 5, 5));
                g.drawArc(2, 7, 11, 8, 0, 180);
            } else if (type == LOCK) {
                g.drawRoundRect(3, 7, 10, 7, 2, 2);
                g.drawArc(5, 2, 6, 9, 0, 180);
            } else {
                Path2D eye = new Path2D.Double();
                eye.moveTo(1, 7.5);
                eye.quadTo(7.5, 1, 14, 7.5);
                eye.quadTo(7.5, 14, 1, 7.5);
                g.draw(eye);
                g.draw(new Ellipse2D.Double(5.5, 5.5, 4, 4));
                if (type == EYE_HIDDEN) {
                    g.drawLine(2, 13, 13, 2);
                }
            }
            g.dispose();
        }
    }
}
