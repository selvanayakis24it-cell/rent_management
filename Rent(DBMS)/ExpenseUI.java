import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class ExpenseUI extends JFrame {

    JTextField userIdField;
    JTextField rentAmountField, monthField, yearField;
    JTextField utilityTypeField, utilityAmountField;
    JTextField summaryMonthField, summaryYearField;
    JTextArea outputArea;
    JTable expenseTable;
    DefaultTableModel tableModel;

    ExpenseService service = new ExpenseService();

    public ExpenseUI() {

        boolean databaseReady = service.initializeDatabase();

        setTitle("Rent & Utility Expense Tracker");
        setSize(1100, 750);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); // center screen

        // Main Panel
        JPanel panel = new JPanel();
        panel.setLayout(new BorderLayout());
        panel.setBackground(new Color(240, 248, 255));

        // Title and Form
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(240, 248, 255));

        JLabel title = new JLabel("Expense Tracker", JLabel.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 22));
        title.setForeground(Color.BLUE);
        topPanel.add(title, BorderLayout.NORTH);

        // Center Panel (Form)
        JPanel formPanel = new JPanel(new GridLayout(17, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        formPanel.add(new JLabel("User ID:"));
        userIdField = new JTextField("1");
        formPanel.add(userIdField);

        // Rent Section
        formPanel.add(new JLabel("Rent Amount:"));
        rentAmountField = new JTextField();
        formPanel.add(rentAmountField);

        formPanel.add(new JLabel("Month:"));
        monthField = new JTextField();
        formPanel.add(monthField);

        formPanel.add(new JLabel("Year:"));
        yearField = new JTextField();
        formPanel.add(yearField);

        JButton addRentBtn = new JButton("Add Rent");
        addRentBtn.setBackground(Color.GREEN);
        formPanel.add(addRentBtn);

        // Utility Section
        formPanel.add(new JLabel("Utility Type:"));
        utilityTypeField = new JTextField();
        formPanel.add(utilityTypeField);

        formPanel.add(new JLabel("Utility Amount:"));
        utilityAmountField = new JTextField();
        formPanel.add(utilityAmountField);

        JButton addUtilityBtn = new JButton("Add Utility");
        addUtilityBtn.setBackground(Color.ORANGE);
        formPanel.add(addUtilityBtn);

        JButton viewTotalBtn = new JButton("View Total");
        viewTotalBtn.setBackground(Color.CYAN);
        formPanel.add(viewTotalBtn);

    formPanel.add(new JLabel("Summary Month:"));
    summaryMonthField = new JTextField();
    formPanel.add(summaryMonthField);

    formPanel.add(new JLabel("Summary Year:"));
    summaryYearField = new JTextField();
    formPanel.add(summaryYearField);

    JButton viewMonthlyBtn = new JButton("View Monthly Summary");
    viewMonthlyBtn.setBackground(Color.PINK);
    formPanel.add(viewMonthlyBtn);

        JButton viewAllRecordsBtn = new JButton("View All Records");
        viewAllRecordsBtn.setBackground(new Color(180, 180, 255));
        formPanel.add(viewAllRecordsBtn);

        JButton loadRecordsBtn = new JButton("Load Records");
        loadRecordsBtn.setBackground(new Color(200, 220, 255));
        formPanel.add(loadRecordsBtn);

        JButton updateSelectedBtn = new JButton("Update Selected");
        updateSelectedBtn.setBackground(new Color(255, 210, 150));
        formPanel.add(updateSelectedBtn);

        JButton deleteSelectedBtn = new JButton("Delete Selected");
        deleteSelectedBtn.setBackground(new Color(255, 160, 160));
        formPanel.add(deleteSelectedBtn);

        formPanel.add(new JLabel(""));
        formPanel.add(new JLabel(""));
        formPanel.add(new JLabel(""));
        formPanel.add(new JLabel(""));

        topPanel.add(formPanel, BorderLayout.CENTER);
        panel.add(topPanel, BorderLayout.NORTH);

        // Records Table
        tableModel = new DefaultTableModel(new Object[]{"Type", "Record ID", "User ID", "Details", "Amount", "Recorded At"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        expenseTable = new JTable(tableModel);
        expenseTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        expenseTable.setRowHeight(24);
        panel.add(new JScrollPane(expenseTable), BorderLayout.CENTER);

        // Output Area
        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setBackground(Color.BLACK);
        outputArea.setForeground(Color.GREEN);
        outputArea.setRows(5);
        panel.add(new JScrollPane(outputArea), BorderLayout.SOUTH);

        outputArea.append(databaseReady
            ? "✅ MySQL backend connected and schema ready\n"
            : "❌ MySQL backend is not ready. Check host, database, credentials, and driver setup.\n");

        add(panel);

        expenseTable.getSelectionModel().addListSelectionListener((ListSelectionEvent event) -> {
            if (event.getValueIsAdjusting()) {
                return;
            }

            int selectedRow = expenseTable.getSelectedRow();
            if (selectedRow < 0) {
                return;
            }

            String type = String.valueOf(tableModel.getValueAt(selectedRow, 0));
            userIdField.setText(String.valueOf(tableModel.getValueAt(selectedRow, 2)));

            if ("Rent".equalsIgnoreCase(type)) {
                rentAmountField.setText(String.valueOf(tableModel.getValueAt(selectedRow, 4)));
                String details = String.valueOf(tableModel.getValueAt(selectedRow, 3));
                String[] parts = details.split(" ");
                if (parts.length >= 2) {
                    monthField.setText(parts[0]);
                    yearField.setText(parts[1]);
                }
                utilityTypeField.setText("");
                utilityAmountField.setText("");
            } else {
                utilityTypeField.setText(String.valueOf(tableModel.getValueAt(selectedRow, 3)));
                utilityAmountField.setText(String.valueOf(tableModel.getValueAt(selectedRow, 4)));
                rentAmountField.setText("");
                monthField.setText("");
                yearField.setText("");
            }
        });

        refreshTable();

        // Actions

        addRentBtn.addActionListener(e -> {
            try {
                int userId = Integer.parseInt(userIdField.getText());
                double amount = Double.parseDouble(rentAmountField.getText());
                String month = monthField.getText();
                int year = Integer.parseInt(yearField.getText());

                boolean added = service.addRent(userId, amount, month, year);
                outputArea.append(added ? "✅ Rent Added\n" : "❌ Rent Not Added\n");

            } catch (Exception ex) {
                outputArea.append("❌ Invalid Input\n");
            }
        });

        addUtilityBtn.addActionListener(e -> {
            try {
                int userId = Integer.parseInt(userIdField.getText());
                String type = utilityTypeField.getText();
                double amount = Double.parseDouble(utilityAmountField.getText());

                boolean added = service.addUtility(userId, type, amount);
                outputArea.append(added ? "✅ Utility Added\n" : "❌ Utility Not Added\n");

            } catch (Exception ex) {
                outputArea.append("❌ Invalid Input\n");
            }
        });

        viewTotalBtn.addActionListener(e -> {
            try {
                int userId = Integer.parseInt(userIdField.getText());
                double total = service.getTotalExpense(userId);
                outputArea.append("💰 Total Expense: " + total + "\n");
            } catch (Exception ex) {
                outputArea.append("❌ Invalid User ID\n");
            }
        });

        viewMonthlyBtn.addActionListener(e -> {
            try {
                int userId = Integer.parseInt(userIdField.getText());
                String month = summaryMonthField.getText();
                int year = Integer.parseInt(summaryYearField.getText());

                String summary = service.getExpenseSummary(userId, month, year);
                outputArea.append(summary + "\n");
            } catch (Exception ex) {
                outputArea.append("❌ Invalid Summary Input\n");
            }
        });

        viewAllRecordsBtn.addActionListener(e -> {
            try {
                refreshTable();
                outputArea.append("✅ Records loaded into the table\n");
            } catch (Exception ex) {
                outputArea.append("❌ Could not load records\n");
            }
        });

        loadRecordsBtn.addActionListener(e -> {
            try {
                refreshTable();
                outputArea.append("✅ Table refreshed\n");
            } catch (Exception ex) {
                outputArea.append("❌ Could not refresh table\n");
            }
        });

        updateSelectedBtn.addActionListener(e -> {
            int selectedRow = expenseTable.getSelectedRow();
            if (selectedRow < 0) {
                outputArea.append("❌ Select a row first\n");
                return;
            }

            try {
                String type = String.valueOf(tableModel.getValueAt(selectedRow, 0));
                int recordId = Integer.parseInt(String.valueOf(tableModel.getValueAt(selectedRow, 1)));
                int userId = Integer.parseInt(userIdField.getText());

                boolean updated;
                if ("Rent".equalsIgnoreCase(type)) {
                    double amount = Double.parseDouble(rentAmountField.getText());
                    String month = monthField.getText();
                    int year = Integer.parseInt(yearField.getText());
                    updated = service.updateRentExpense(recordId, userId, amount, month, year);
                } else {
                    String utilityType = utilityTypeField.getText();
                    double amount = Double.parseDouble(utilityAmountField.getText());
                    updated = service.updateUtilityExpense(recordId, userId, utilityType, amount);
                }

                if (updated) {
                    outputArea.append("✅ Record updated\n");
                    refreshTable();
                } else {
                    outputArea.append("❌ Record not updated\n");
                }
            } catch (Exception ex) {
                outputArea.append("❌ Invalid update input\n");
            }
        });

        deleteSelectedBtn.addActionListener(e -> {
            int selectedRow = expenseTable.getSelectedRow();
            if (selectedRow < 0) {
                outputArea.append("❌ Select a row first\n");
                return;
            }

            try {
                String type = String.valueOf(tableModel.getValueAt(selectedRow, 0));
                int recordId = Integer.parseInt(String.valueOf(tableModel.getValueAt(selectedRow, 1)));
                int userId = Integer.parseInt(String.valueOf(tableModel.getValueAt(selectedRow, 2)));

                boolean deleted = "Rent".equalsIgnoreCase(type)
                        ? service.deleteRentExpense(recordId, userId)
                        : service.deleteUtilityExpense(recordId, userId);

                if (deleted) {
                    outputArea.append("✅ Record deleted\n");
                    refreshTable();
                } else {
                    outputArea.append("❌ Record not deleted\n");
                }
            } catch (Exception ex) {
                outputArea.append("❌ Invalid delete input\n");
            }
        });

        setVisible(true);
    }

    private void refreshTable() {
        int userId = Integer.parseInt(userIdField.getText().trim());
        java.util.List<Object[]> rows = service.getAllRecordRows(userId);

        tableModel.setRowCount(0);
        for (Object[] row : rows) {
            tableModel.addRow(new Object[]{
                    row[0],
                    row[1],
                    row[2],
                    row[3],
                    row[4],
                    row[5]
            });
        }
    }

    public static void main(String[] args) {
        new ExpenseUI();
    }
}