
package edu.alexu.dhc.gui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class ProjectDashboard extends JFrame {

    private final JTextField targetHash = new JTextField(64);
    private final JTextField charset =new JTextField("abcdefghijklmnopqrstuvwxyz0123456789");

    private final JSpinner passwordLength = new JSpinner(new SpinnerNumberModel(5, 1, 20, 1));

    private final JLabel coordinatorStatus = new JLabel("Coordinator: Not integrated");

    private final JLabel searchStatus = new JLabel("Status: Waiting");

    private final JLabel resultLabel = new JLabel("Result: Not found");

    private final JProgressBar progress = new JProgressBar(0, 100);

    private final DefaultTableModel tableModel = new DefaultTableModel(new String[]{"Worker", "Hostname", "Status", "Active Cores"},0);

    public ProjectDashboard() {

        setTitle("Parallel & Distributed Hash Cracker");
        setSize(950, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout(15, 15));

        add(createHeader(), BorderLayout.NORTH);
        add(createMainPanel(), BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);

        setVisible(true);
    }

    private JPanel createHeader() {

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 10, 20));

        JLabel title = new JLabel("Distributed Hash Cracker");
        title.setFont(new Font("Arial", Font.BOLD, 24));

        coordinatorStatus.setForeground(Color.RED);

        panel.add(title, BorderLayout.WEST);
        panel.add(coordinatorStatus, BorderLayout.EAST);

        return panel;
    }

    private JPanel createMainPanel() {

        JPanel panel = new JPanel(new GridLayout(2, 1, 10, 10));

        panel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        panel.add(createConfigurationPanel());
        panel.add(createWorkersPanel());

        return panel;
    }

    private JPanel createConfigurationPanel() {

        JPanel panel = new JPanel(new GridLayout(6, 2, 10, 10));

        panel.setBorder(BorderFactory.createTitledBorder("Task Configuration"));

        panel.add(new JLabel("Target SHA-256:"));
        panel.add(targetHash);

        panel.add(new JLabel("Character Set:"));
        panel.add(charset);

        panel.add(new JLabel("Password Length:"));
        panel.add(passwordLength);

        panel.add(new JLabel("Search Progress:"));
        panel.add(progress);

        panel.add(new JLabel("Search Status:"));
        panel.add(searchStatus);

        panel.add(new JLabel("Found Candidate:"));
        panel.add(resultLabel);

        return panel;
    }

    private JPanel createWorkersPanel() {

        JPanel panel = new JPanel(new BorderLayout());

        panel.setBorder(BorderFactory.createTitledBorder("Connected Workers"));

        JTable workersTable = new JTable(tableModel);

        panel.add(new JScrollPane(workersTable), BorderLayout.CENTER);

        return panel;
    }

    private JPanel createFooter() {

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton statusButton = new JButton("Project Status");

        statusButton.addActionListener(e -> JOptionPane.showMessageDialog( this,"Coordinator integration is pending.\n" + "Worker communication is not connected to this GUI yet." ));

        panel.add(statusButton);

        return panel;
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(ProjectDashboard::new);
    }
}
