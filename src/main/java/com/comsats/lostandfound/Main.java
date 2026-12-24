package com.comsats.lostandfound;

import com.comsats.lostandfound.service.LostAndFoundService;
import com.comsats.lostandfound.storage.CsvStorage;
import com.comsats.lostandfound.ui.LoginDialog;
import com.comsats.lostandfound.ui.LostAndFoundApp;
import com.comsats.lostandfound.ui.Role;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;

/**
 * Entry point of the COMSATS Lost and Found Management System.
 *
 * <p>Run with no arguments for the desktop application. Records are stored in
 * the {@code data} folder next to where the program is started, unless a
 * different folder is passed as the first argument.</p>
 */
public class Main {

    public static void main(String[] args) {
        Path dataFolder = args.length > 0 ? Path.of(args[0]) : Path.of("data");
        LostAndFoundService service = new LostAndFoundService(new CsvStorage(dataFolder));

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // The default look and feel is fine if the system one fails.
            }

            Role role = new LoginDialog().showAndGetRole();
            if (role == null) {
                return; // user closed the welcome screen
            }
            LostAndFoundApp app = new LostAndFoundApp(service, role);
            app.setVisible(true);
        });
    }
}
