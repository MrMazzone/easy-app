# TextBox

`TextBox()`

A box to type one line of text in.

| Property      | Default Value | Description                                                          |
| ------------- | ------------- | -------------------------------------------------------------------- |
| `text`        | ""            | The text in the box. It is always a string.                          |
| `handler`     | None          | The name of the function to run every time the text is changed by typing. |
| `placeholder` | ""            | A gray hint that shows while the box is empty.                       |
| `password`    | False         | True = Hide what is typed.                                           |
| `enabled`     | True          | False = Text cannot be typed.                                        |

It also has the [layout](layout.md) and [style](colors-and-style.md) properties.

| Method     | Description             |
| ---------- | ----------------------- |
| `.clear()` | Used to empty the box.  |

## Getting a Number

Use `int()` or `float()` on the text. If the text is not a number, Python raises a `ValueError`, so check for it.

```python
import easy_app

easy_app.load_app()

age_box = easy_app.TextBox(placeholder = "How old are you?")


def next_year():
    try:
        age = int(age_box.text)
        answer.text = "Next year you will be " + str(age + 1)
    except ValueError:
        easy_app.show_error("Please type a whole number.")


easy_app.Button("Next Year", next_year)
answer = easy_app.Label("")

easy_app.end()
```

## Pressing Enter

```python
import easy_app

easy_app.load_app()


def say_hello():
    greeting.text = "Hello, " + name_box.text
    name_box.clear()


name_box = easy_app.TextBox(placeholder = "Type your name and press Enter")
name_box.event_setup("<Return>", say_hello)
name_box.focus()
greeting = easy_app.Label("")

easy_app.end()
```
