# Colors and Style

## Color Values

Colors work the same as in Easy Draw. You can use:

* A color name as a string: `"red"`, `"light blue"`, `"midnight blue"`
* A hexadecimal value as a string: `"#FF8800"`
* An RGB tuple: `(255, 136, 0)`

`rgb_convert((255, 136, 0))` changes an RGB tuple into its hexadecimal value.

## Style Properties

Every widget except [Canvas](canvas.md) has these properties:

| Property           | Default Value | Description                                                            |
| ------------------ | ------------- | ---------------------------------------------------------------------- |
| `text_color`       | None          | The color of the words. None = Easy App picks one that can be read on the background. |
| `background_color` | None          | The color behind the words.                                            |
| `font`             | None          | The font family. The font must be installed on the computer to be used. |
| `size`             | None          | The font size.                                                         |
| `bold`             | False         | When set to True, it bolds the text.                                   |
| `italic`           | False         | When set to True, it italicizes the text.                              |
| `underline`        | False         | When set to True, it underlines the text.                              |
| `border_color`     | None          | Color of the border.                                                   |
| `border_width`     | 0             | Size of the border in pixels.                                          |

Example:

```python
import easy_app

easy_app.load_app()

easy_app.Label(
    "Warning!",
    text_color = "white",
    background_color = "red",
    font = "Courier New",
    size = 30,
    bold = True,
    border_color = "black",
    border_width = 4
)

easy_app.end()
```

## Changing a Widget

Every property can be read and changed after the widget is made.

```python
label = easy_app.Label("Hello")

label.text = "Goodbye"
label.text_color = "blue"
print(label.text)

# Use .set_property() to change more than one at a time.
label.set_property(text = "Hello again", size = 30, bold = True)
```

## Widget Methods

Every widget has these methods:

| Method                          | Description                                                       |
| ------------------------------- | ----------------------------------------------------------------- |
| `.set_property()`               | Used to change one or more properties.                            |
| `.event_setup(event, handler)`  | Used to run a function when an [event](event-handling.md) happens. |
| `.focus()`                      | Used to put the keyboard in the widget, ready for typing.         |
| `.erase()`                      | Used to remove the widget from the app.                           |
| `.to_string()`                  | Used to get information about the widget as a string.             |
