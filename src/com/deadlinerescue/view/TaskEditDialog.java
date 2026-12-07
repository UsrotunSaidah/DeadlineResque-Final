package com.deadlinerescue.view;

import com.deadlinerescue.controller.AppController;
import com.deadlinerescue.model.Task;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;

/** Form dialog (Bahasa Indonesia) shared by the task list ("Tambah Tugas") and Task Detail ("Edit Tugas"). */
final class TaskEditDialog {
    private static final DateTimeFormatter DUE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private TaskEditDialog() {
    }

    /**
     * Shows the form. With {@code existing == null} a new task is created and added; otherwise the
     * given task is edited in place.
     *
     * @return the saved task, or {@code null} when the user cancelled
     */
    static Task show(Component parent, AppController appController, Task existing) {
        boolean creating = existing == null;
        Task source = creating ? new Task() : existing;
        LocalDateTime defaultDue = LocalDateTime.now().plusDays(1).withHour(23).withMinute(59).withSecond(0).withNano(0);

        JTextField titleField = field(creating ? "" : source.getTitle());
        JTextArea descriptionArea = new JTextArea(creating || source.getDescription() == null ? "" : source.getDescription(), 3, 20);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(Theme.font(13, Font.PLAIN));
        descriptionArea.setForeground(Theme.TEXT);
        descriptionArea.setBackground(Theme.WHITE);
        descriptionArea.setBorder(new EmptyBorder(6, 10, 6, 10));
        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setBorder(BorderFactory.createEmptyBorder());
        descriptionScroll.setPreferredSize(new Dimension(100, 74));
        JPanel descriptionBox = framed(descriptionScroll, descriptionArea);

        JTextField projectField = field(source.getProject());
        LocalDateTime due = creating ? defaultDue : source.getDueDate();
        JTextField dueField = field(due == null ? "" : due.format(DUE_FORMAT));
        JSpinner importance = spinner(new SpinnerNumberModel(source.getImportance(), 1, 5, 1));
        JSpinner difficulty = spinner(new SpinnerNumberModel(source.getDifficulty(), 1, 5, 1));
        JSpinner estimate = spinner(new SpinnerNumberModel(source.getEstimatedHours(), 0.5, 500.0, 0.5));

        String dialogTitle = creating ? "Tambah Tugas" : "Edit Tugas";
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, dialogTitle, JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setResizable(false);
        dialog.getContentPane().setBackground(Theme.BG_APP);
        dialog.setLayout(new BorderLayout());

        // ---- header
        JPanel header = new JPanel(new BorderLayout(0, 2));
        header.setBackground(Theme.HEADER_BAR);
        header.setBorder(new EmptyBorder(16, 24, 14, 24));
        JLabel heading = new JLabel(dialogTitle);
        heading.setFont(Theme.font(18, Font.BOLD));
        heading.setForeground(Theme.TEXT);
        JLabel subheading = new JLabel(creating ? "Isi detail tugas baru kamu di bawah ini."
                : "Perbarui detail tugas kamu di bawah ini.");
        subheading.setFont(Theme.font(12, Font.PLAIN));
        subheading.setForeground(Theme.TEXT_MUTED);
        header.add(heading, BorderLayout.NORTH);
        header.add(subheading, BorderLayout.CENTER);
        dialog.add(header, BorderLayout.NORTH);

        // ---- body
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(16, 24, 4, 24));
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        c.anchor = GridBagConstraints.NORTHWEST;

        addRow(body, c, 0, 0, 6, group("Judul Tugas *", titleField, null));
        addRow(body, c, 1, 0, 6, group("Deskripsi", descriptionBox, null));
        addRow(body, c, 2, 0, 3, group("Kategori", projectField, null));
        addRow(body, c, 2, 3, 3, group("Tenggat Waktu", dueField, "Format: yyyy-MM-dd HH:mm"));
        addRow(body, c, 3, 0, 2, group("Kepentingan (1-5)", framedSpinner(importance), "1 rendah, 5 sangat penting"));
        addRow(body, c, 3, 2, 2, group("Kesulitan (1-5)", framedSpinner(difficulty), "1 mudah, 5 sulit"));
        addRow(body, c, 3, 4, 2, group("Estimasi (jam)", framedSpinner(estimate), "Perkiraan waktu kerja"));
        dialog.add(body, BorderLayout.CENTER);

        // ---- footer
        JLabel error = new JLabel(" ");
        error.setFont(Theme.font(12, Font.PLAIN));
        error.setForeground(Theme.RED);
        ActionButton cancel = new ActionButton("Batal", Theme.TAN, Theme.TEXT, false);
        ActionButton save = new ActionButton(creating ? "Simpan Tugas" : "Simpan Perubahan", Theme.SAGE, Theme.WHITE, false);
        cancel.setPreferredSize(new Dimension(90, 36));
        save.setPreferredSize(new Dimension(creating ? 130 : 160, 36));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(save);
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(8, 24, 18, 24));
        footer.add(error, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);
        dialog.add(footer, BorderLayout.SOUTH);

        Task[] saved = new Task[1];
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            if (titleField.getText().isBlank()) {
                error.setText("Judul tugas tidak boleh kosong.");
                titleField.requestFocusInWindow();
                return;
            }
            LocalDateTime parsedDue = null;
            String dueText = dueField.getText().trim();
            if (!dueText.isEmpty()) {
                try {
                    parsedDue = LocalDateTime.parse(dueText.replace(' ', 'T'));
                } catch (DateTimeParseException ex) {
                    error.setText("Format tenggat harus yyyy-MM-dd HH:mm, contoh 2026-12-10 23:59.");
                    dueField.requestFocusInWindow();
                    return;
                }
            }
            commit(importance);
            commit(difficulty);
            commit(estimate);
            source.setTitle(titleField.getText().trim());
            source.setDescription(descriptionArea.getText().trim());
            source.setProject(projectField.getText().trim());
            source.setDueDate(parsedDue);
            source.setImportance(((Number) importance.getValue()).intValue());
            source.setDifficulty(((Number) difficulty.getValue()).intValue());
            source.setEstimatedHours(((Number) estimate.getValue()).doubleValue());
            if (creating) {
                appController.getTaskController().addTask(source);
            } else {
                appController.getTaskController().updateTask(source);
            }
            saved[0] = source;
            dialog.dispose();
        });
        dialog.getRootPane().setDefaultButton(null);
        dialog.getRootPane().registerKeyboardAction(event -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        dialog.setMinimumSize(new Dimension(560, 0));
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        titleField.requestFocusInWindow();
        dialog.setVisible(true);
        return saved[0];
    }

    // ---- helpers ---------------------------------------------------------------------------

    private static void commit(JSpinner spinner) {
        try {
            spinner.commitEdit();
        } catch (java.text.ParseException ignored) {
            // keep the last valid value
        }
    }

    /** Places a component on a 6-column grid. */
    private static void addRow(JPanel body, GridBagConstraints c, int row, int column, int span, JComponent component) {
        c.gridy = row;
        c.gridx = column;
        c.gridwidth = span;
        c.insets = new Insets(0, column == 0 ? 0 : 6, 12, column + span == 6 ? 0 : 6);
        body.add(component, c);
    }

    /** Label on top, input below, optional muted hint underneath. */
    private static JPanel group(String label, JComponent input, String hint) {
        JPanel group = new JPanel(new BorderLayout(0, 5));
        group.setOpaque(false);
        JLabel text = new JLabel(label);
        text.setFont(Theme.font(12, Font.BOLD));
        text.setForeground(Theme.TEXT);
        group.add(text, BorderLayout.NORTH);
        group.add(input, BorderLayout.CENTER);
        if (hint != null) {
            JLabel note = new JLabel(hint);
            note.setFont(Theme.font(11, Font.PLAIN));
            note.setForeground(Theme.TEXT_MUTED);
            group.add(note, BorderLayout.SOUTH);
        }
        return group;
    }

    private static JTextField field(String text) {
        JTextField field = new JTextField(text == null ? "" : text);
        field.setFont(Theme.font(13, Font.PLAIN));
        field.setForeground(Theme.TEXT);
        field.setBackground(Theme.WHITE);
        field.setCaretColor(Theme.SAGE);
        field.setPreferredSize(new Dimension(100, 36));
        applyBorder(field, field);
        return field;
    }

    private static JSpinner spinner(SpinnerNumberModel model) {
        JSpinner spinner = new JSpinner(model);
        spinner.setFont(Theme.font(13, Font.PLAIN));
        JTextField editor = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
        editor.setFont(Theme.font(13, Font.PLAIN));
        editor.setForeground(Theme.TEXT);
        editor.setBackground(Theme.WHITE);
        editor.setBorder(new EmptyBorder(0, 6, 0, 2));
        spinner.setBorder(BorderFactory.createEmptyBorder());
        return spinner;
    }

    private static JPanel framedSpinner(JSpinner spinner) {
        JTextField editor = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
        JPanel panel = framed(spinner, editor);
        panel.setPreferredSize(new Dimension(100, 36));
        return panel;
    }

    /** Wraps a component in a rounded frame that turns sage-green while {@code focusSource} has focus. */
    private static JPanel framed(JComponent inner, JComponent focusSource) {
        JPanel frame = new JPanel(new BorderLayout());
        frame.setBackground(Theme.WHITE);
        frame.add(inner, BorderLayout.CENTER);
        applyBorder(frame, focusSource);
        return frame;
    }

    private static void applyBorder(JComponent target, JComponent focusSource) {
        RoundedBorder normal = new RoundedBorder(Theme.TAN.darker(), 1f, target == focusSource);
        RoundedBorder focused = new RoundedBorder(Theme.SAGE, 2f, target == focusSource);
        target.setBorder(normal);
        focusSource.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                target.setBorder(focused);
                target.repaint();
            }

            @Override
            public void focusLost(FocusEvent event) {
                target.setBorder(normal);
                target.repaint();
            }
        });
    }

    /** Rounded outline border; pads the content so text does not touch the edge. */
    private static final class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final float width;
        private final boolean padded;

        RoundedBorder(Color color, float width, boolean padded) {
            this.color = color;
            this.width = width;
            this.padded = padded;
        }

        @Override
        public void paintBorder(Component c, Graphics graphics, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.setStroke(new BasicStroke(width));
            float inset = width / 2f;
            g.drawRoundRect(Math.round(x + inset), Math.round(y + inset),
                    Math.round(w - width - 1), Math.round(h - width - 1), 10, 10);
            g.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return padded ? new Insets(4, 10, 4, 10) : new Insets(2, 2, 2, 2);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            Insets value = getBorderInsets(c);
            insets.set(value.top, value.left, value.bottom, value.right);
            return insets;
        }
    }
}