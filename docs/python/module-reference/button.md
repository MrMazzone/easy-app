# Button

`Button(text, handler)`

Runs a function when it is clicked.

| Property  | Default Value | Description                                                                          |
| --------- | ------------- | ------------------------------------------------------------------------------------ |
| `text`    | ""            | The words on the button.                                                             |
| `handler` | None          | The name of the function to run when the button is clicked.                          |
| `image`   | None          | A picture made with [`open_image()`](images.md) to show on the button.               |
| `enabled` | True          | <p>True = Button can be clicked.</p><p>False = Button is gray and cannot be clicked.</p> |

It also has the [layout](layout.md) and [style](colors-and-style.md) properties.

Example:

```python
import easy_app

easy_app.load_app()

clicks = 0


def count_click():
    global clicks
    clicks = clicks + 1
    label.text = "Clicks: " + str(clicks)
    if clicks == 10:
        button.enabled = False


label = easy_app.Label("Clicks: 0")
button = easy_app.Button("Click me", count_click)

easy_app.end()
```

## Many Buttons, One Function

A handler can have an `event` parameter. `event.widget` is the button that was clicked.

```python
import easy_app

easy_app.load_app()


def change_color(event):
    easy_app.set_app_color(event.widget.text)


for color in ["pink", "light green", "light blue"]:
    easy_app.Button(color, change_color)

easy_app.end()
```
