# Dialogs

Dialogs pop up over your app. Your program waits until the person answers.

## Showing a Message

| Method                                            | Description                               |
| ------------------------------------------------- | ----------------------------------------- |
| `EasyApp.showMessage(text)` / `showMessage(text, title)` | Shows a message.                   |
| `EasyApp.showWarning(text)`                       | Shows a warning.                          |
| `EasyApp.showError(text)`                         | Shows an error.                           |

## Asking a Question

| Method                                                    | What it returns                                               |
| --------------------------------------------------------- | ------------------------------------------------------------- |
| `EasyApp.askYesNo(text)`                                  | true for Yes, or false for No.                                |
| `EasyApp.askOkCancel(text)`                               | true for OK, or false for Cancel.                             |
| `EasyApp.askChoice(text, choice, choice, ...)`            | The text of the button that was clicked.                      |
| `EasyApp.askText(text)` / `askText(text, value)`          | A String, or null for Cancel. `value` is what the box starts with. |
| `EasyApp.askInteger(text)` / `askInteger(text, min, max)` | An Integer, or null for Cancel.                               |
| `EasyApp.askDouble(text)` / `askDouble(text, min, max)`   | A Double, or null for Cancel.                                 |

If a number is not from `min` to `max`, the dialog says why and waits for a new one.

Example:

```java
public class Main {
    private static EasyApp.Label label;

    public static void main(String[] args) {
        EasyApp.loadApp();

        new EasyApp.Button("Play", () -> play());
        label = new EasyApp.Label("");

        EasyApp.end();
    }

    private static void play() {
        String name = EasyApp.askText("What is your name?", "Player 1");
        if (name == null) {
            return;
        }
        Integer level = EasyApp.askInteger("What level? (1 to 10)", 1, 10);
        if (level == null) {
            return;
        }
        String color = EasyApp.askChoice("Pick a team.", "Red", "Blue");
        label.setText(name + " is on level " + level + " for team " + color);
    }
}
```

{% hint style="warning" %}
Keep the answer in an `Integer` or `Double`, not an `int` or `double`. If the person clicks Cancel, the answer is `null`, and an `int` cannot be `null`.
{% endhint %}

![A message in the shopping list app](../../images/dialog.png)
