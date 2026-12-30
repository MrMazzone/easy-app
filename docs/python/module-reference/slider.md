# Slider

`Slider(start, end)`

A handle to slide between two numbers.

| Property     | Default Value | Description                                                     |
| ------------ | ------------- | --------------------------------------------------------------- |
| `start`      | 0             | The smallest number.                                            |
| `end`        | 100           | The biggest number.                                             |
| `handler`    | None          | The name of the function to run when the slider is moved.       |
| `value`      | `start`       | The number the slider is on.                                    |
| `step`       | 1             | How much the number changes at a time.                          |
| `vertical`   | False         | True = Slides up and down.                                      |
| `show_value` | True          | False = Hide the number next to the slider.                     |
| `enabled`    | True          | False = Slider cannot be moved.                                 |

It also has the [layout](layout.md) and [style](colors-and-style.md) properties.

Example:

```python
import easy_app

easy_app.load_app()


def change_circle():
    circle.radius = size_slider.value


easy_app.Canvas(300, 300)
circle = easy_app.Circle((150, 150), 50, color = "orange")

size_slider = easy_app.Slider(10, 150, change_circle, value = 50, width = 300)

easy_app.end()
```
