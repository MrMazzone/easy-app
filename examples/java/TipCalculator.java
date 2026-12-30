// Tip Calculator
// Shows: text boxes, a dropdown, a button, a grid, and checking what was typed.

public class TipCalculator {
    private static EasyApp.TextBox billBox;
    private static EasyApp.Dropdown tipMenu;
    private static EasyApp.Label result;

    public static void main(String[] args) {
        EasyApp.loadApp("Tip Calculator", "#f4f6f8");

        EasyApp.Label title = new EasyApp.Label("Tip Calculator");
        title.setSize(24);
        title.setBold(true);

        EasyApp.Label billLabel = new EasyApp.Label("Bill:");
        billLabel.setGrid(0, 0);
        billBox = new EasyApp.TextBox();
        billBox.setPlaceholder("0.00");
        billBox.setGrid(0, 1);

        EasyApp.Label tipLabel = new EasyApp.Label("Tip %:");
        tipLabel.setGrid(1, 0);
        tipMenu = new EasyApp.Dropdown("10", "15", "18", "20", "25");
        tipMenu.setSelected("20");
        tipMenu.setGrid(1, 1);
        tipMenu.setAlign("stretch");

        EasyApp.Button button = new EasyApp.Button("Calculate", () -> calculate());
        button.setGrid(2, 0, 1, 2);
        button.setAlign("stretch");

        result = new EasyApp.Label("");
        result.setSize(16);

        // Pressing Enter does the same thing as the button.
        EasyApp.appEventSetup("<Return>", () -> calculate());
        billBox.focus();

        EasyApp.end();
    }

    private static void calculate() {
        try {
            double bill = Double.parseDouble(billBox.getText());
            double tip = bill * Integer.parseInt(tipMenu.getSelected()) / 100;
            result.setText(String.format("Tip: $%.2f     Total: $%.2f", tip, bill + tip));
        } catch (NumberFormatException error) {
            EasyApp.showError("Please type a number for the bill.");
        }
    }
}
