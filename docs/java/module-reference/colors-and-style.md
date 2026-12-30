# Colors and Style

## Color Values

Colors work the same as in Easy Draw. Every color setter takes one of these:

* A color name: `setTextColor("light blue")`
* A hexadecimal value: `setTextColor("#FF8800")`
* Red, green, and blue values from 0 to 255: `setTextColor(255, 136, 0)`

`EasyApp.rgbConvert(255, 136, 0)` changes red, green, and blue values into a hexadecimal value.

## Style Methods

Every widget except [Canvas](canvas.md) has these methods:

| Method                       | Default         | Description                                                             |
| ---------------------------- | --------------- | ----------------------------------------------------------------------- |
| `setTextColor(color)`        | null            | The color of the words. null = Easy App picks one that can be read on the background. |
| `setBackgroundColor(color)`  | null            | The color behind the words.                                             |
| `setFont(font)`              | null            | The font family. The font must be installed on the computer to be used. |
| `setSize(size)`              | The normal size | The font size.                                                          |
| `setBold(bold)`              | false           | Bolds the text.                                                         |
| `setItalic(italic)`          | false           | Italicizes the text.                                                    |
| `setUnderline(underline)`    | false           | Underlines the text.                                                    |
| `setBorderColor(color)`      | null            | Color of the border.                                                    |
| `setBorderWidth(width)`      | 0               | Size of the border in pixels.                                           |

They have matching getters, like `getTextColor()`, `getSize()`, and `isBold()`.

Example:

```java
EasyApp.Label warning = new EasyApp.Label("Warning!");
warning.setTextColor("white");
warning.setBackgroundColor(255, 0, 0);
warning.setFont("Courier New");
warning.setSize(30);
warning.setBold(true);
warning.setBorderColor("black");
warning.setBorderWidth(4);
```

## Widget Methods

Every widget also has these methods:

| Method                       | Description                                                       |
| ---------------------------- | ----------------------------------------------------------------- |
| `eventSetup(event, handler)` | Used to run code when an [event](event-handling.md) happens.      |
| `focus()`                    | Used to put the keyboard in the widget, ready for typing.         |
| `erase()`                    | Used to remove the widget from the app.                           |
| `toString()`                 | Used to get information about the widget as a String.             |
