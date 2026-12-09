package edu.unprg.app;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import vista.frmLogin;

public class PySGRAL {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            frmLogin login = new frmLogin();
            login.setLocationRelativeTo(null);
            login.setVisible(true);
        });
    }
}
