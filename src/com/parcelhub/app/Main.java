package com.parcelhub.app;

import com.parcelhub.platform.DemoDataSeeder;
import com.parcelhub.ui.LoginFrame;
import com.parcelhub.ui.Theme;

import javax.swing.SwingUtilities;

/** Starts the desktop application with simulated demo data. */
public class Main {
    public static void main(String[] args) {
        DemoDataSeeder.seedIfEmpty();
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new LoginFrame().setVisible(true);
        });
    }
}
