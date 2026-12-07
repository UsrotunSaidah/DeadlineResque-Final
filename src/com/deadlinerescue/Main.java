package com.deadlinerescue;

import com.deadlinerescue.view.MainFrame;
import com.deadlinerescue.controller.AppController;
import java.io.IOException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                AppController appController = new AppController();
                MainFrame mainFrame = new MainFrame(appController);
                mainFrame.setVisible(true);
            } catch (IOException exception) {
                JOptionPane.showMessageDialog(null,
                        "Could not load application data: " + exception.getMessage(),
                        "Deadline Rescue", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
