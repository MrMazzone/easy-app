# CheckBox

`new EasyApp.CheckBox(text)`

A box that is checked or not checked.

| Method                                | Default | Description                                          |
| ------------------------------------- | ------- | ---------------------------------------------------- |
| `setText(text)` / `getText()`         |         | The words next to the box.                           |
| `setHandler(handler)`                 | None    | The code to run when the box is checked or unchecked. |
| `setChecked(checked)` / `isChecked()` | false   | true = Box is checked. false = Box is not checked.   |
| `setEnabled(enabled)` / `isEnabled()` | true    | false = Box cannot be changed.                       |

It also has the [layout](layout.md) and [style](colors-and-style.md) methods.

Example:

```java
public class Main {
    private static EasyApp.CheckBox cheese;
    private static EasyApp.CheckBox olives;
    private static EasyApp.Label total;

    public static void main(String[] args) {
        EasyApp.loadApp("Pizza");

        cheese = new EasyApp.CheckBox("Extra cheese ($2)");
        cheese.setHandler(() -> updatePrice());
        olives = new EasyApp.CheckBox("Olives ($1)");
        olives.setHandler(() -> updatePrice());
        total = new EasyApp.Label("Total: $10");

        EasyApp.end();
    }

    private static void updatePrice() {
        int price = 10;
        if (cheese.isChecked()) {
            price += 2;
        }
        if (olives.isChecked()) {
            price += 1;
        }
        total.setText("Total: $" + price);
    }
}
```
