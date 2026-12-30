# Frame

`Frame()`

A box that holds other widgets. Every frame has its own stack and its own grid.

Put a widget in a frame with `frame = ` when you make the widget.

| Property  | Default Value | Description                                                                                            |
| --------- | ------------- | ------------------------------------------------------------------------------------------------------ |
| `padding` | None          | The space inside the frame's edge in pixels. None = 10 with a border or background color, or else 0.    |
| `spacing` | 10            | The space between the widgets inside in pixels.                                                        |

It also has the [layout](layout.md) and [style](colors-and-style.md) properties.

Example:

```python
import easy_app

easy_app.load_app()

left = easy_app.Frame(row = 0, column = 0, background_color = "light yellow")
right = easy_app.Frame(row = 0, column = 1, border_color = "gray")

easy_app.Label("Pick a color", frame = left, bold = True)
easy_app.Button("Red", frame = left)
easy_app.Button("Blue", frame = left)

easy_app.Label("Pick a size", frame = right, bold = True)
easy_app.RadioButtons(["Small", "Medium", "Large"], frame = right)

easy_app.end()
```

{% hint style="info" %}
Hiding a frame (`visible = False`) or erasing it (`.erase()`) does the same to everything inside it. That is how you make an app with [more than one screen](layout.md#making-screens).
{% endhint %}
