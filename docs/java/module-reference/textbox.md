# TextBox

`new EasyApp.TextBox()` or `new EasyApp.TextBox(text)`

A box to type one line of text in.

| Method                                      | Default | Description                                               |
| ------------------------------------------- | ------- | --------------------------------------------------------- |
| `setText(text)` / `getText()`               | ""      | The text in the box. It is always a String.               |
| `setHandler(handler)`                       | None    | The code to run every time the text is changed by typing. |
| `setPlaceholder(text)` / `getPlaceholder()` | ""      | A gray hint that shows while the box is empty.            |
| `setPassword(password)` / `isPassword()`    | false   | true = Hide what is typed.                                |
| `setEnabled(enabled)` / `isEnabled()`       | true    | false = Text cannot be typed.                             |
| `clear()`                                   |         | Used to empty the box.                                    |

It also has the [layout](layout.md) and [style](colors-and-style.md) methods.

## Getting a Number

Use `Integer.parseInt()` or `Double.parseDouble()` on the text. If the text is not a number, Java throws a `NumberFormatException`, so check for it.

```java
EasyApp.TextBox ageBox = new EasyApp.TextBox();
ageBox.setPlaceholder("How old are you?");
EasyApp.Button button = new EasyApp.Button("Next Year");
EasyApp.Label answer = new EasyApp.Label("");

button.setHandler(() -> {
    try {
        int age = Integer.parseInt(ageBox.getText());
        answer.setText("Next year you will be " + (age + 1));
    } catch (NumberFormatException error) {
        EasyApp.showError("Please type a whole number.");
    }
});
```

## Pressing Enter

```java
EasyApp.TextBox nameBox = new EasyApp.TextBox();
EasyApp.Label greeting = new EasyApp.Label("Type your name and press Enter");

nameBox.eventSetup("<Return>", () -> {
    greeting.setText("Hello, " + nameBox.getText());
    nameBox.clear();
});
nameBox.focus();
```
