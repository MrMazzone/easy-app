# Button

`new EasyApp.Button(text)` or `new EasyApp.Button(text, handler)`

Runs code when it is clicked.

| Method                               | Description                                                                            |
| ------------------------------------ | -------------------------------------------------------------------------------------- |
| `setText(text)` / `getText()`        | The words on the button.                                                               |
| `setHandler(handler)`                | The code to run when the button is clicked.                                            |
| `setImage(image)` / `getImage()`     | A picture made with [`EasyApp.openImage()`](images.md) to show on the button.          |
| `setEnabled(enabled)` / `isEnabled()` | true = Button can be clicked. false = Button is gray and cannot be clicked. Default is true. |

It also has the [layout](layout.md) and [style](colors-and-style.md) methods.

Example:

```java
public class Main {
    private static int clicks = 0;
    private static EasyApp.Label label;

    public static void main(String[] args) {
        EasyApp.loadApp();

        label = new EasyApp.Label("Clicks: 0");
        new EasyApp.Button("Click me", () -> countClick());

        EasyApp.end();
    }

    private static void countClick() {
        clicks++;
        label.setText("Clicks: " + clicks);
    }
}
```

## Many Buttons, One Method

A handler can have an `event`. `event.widget` is the button that was clicked.

```java
public class Main {
    public static void main(String[] args) {
        EasyApp.loadApp();

        for (String color : new String[] {"pink", "light green", "light blue"}) {
            new EasyApp.Button(color, event -> changeColor(event));
        }

        EasyApp.end();
    }

    private static void changeColor(EasyApp.Event event) {
        EasyApp.Button clicked = (EasyApp.Button) event.widget;
        EasyApp.setAppColor(clicked.getText());
    }
}
```
