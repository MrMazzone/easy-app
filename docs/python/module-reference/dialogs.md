# Dialogs

Dialogs pop up over your app. Your program waits until the person answers.

## Showing a Message

| Function                    | Description                                       |
| --------------------------- | ------------------------------------------------- |
| `show_message(text, title)` | Shows a message. The title is optional.           |
| `show_warning(text, title)` | Shows a warning. The title is "Warning" unless you change it. |
| `show_error(text, title)`   | Shows an error. The title is "Error" unless you change it. |

## Asking a Question

| Function                            | What it returns                                                       |
| ----------------------------------- | --------------------------------------------------------------------- |
| `ask_yes_no(text, title)`           | True for Yes, or False for No.                                        |
| `ask_ok_cancel(text, title)`        | True for OK, or False for Cancel.                                     |
| `ask_choice(text, choices, title)`  | The text of the button that was clicked. `choices` is a list of buttons. |
| `ask_text(text, title)`             | A string, or None for Cancel.                                         |
| `ask_integer(text, title)`          | An int, or None for Cancel.                                           |
| `ask_float(text, title)`            | A float, or None for Cancel.                                          |

`ask_text()`, `ask_integer()`, and `ask_float()` also have a `value` option, which is what the box starts with.

`ask_integer()` and `ask_float()` have `min` and `max` options too. If the number does not fit, the dialog says why and waits for a new one.

Example:

```python
import easy_app

easy_app.load_app()


def play():
    name = easy_app.ask_text("What is your name?", value = "Player 1")
    if name is None:
        return
    level = easy_app.ask_integer("What level? (1 to 10)", min = 1, max = 10)
    if level is None:
        return
    color = easy_app.ask_choice("Pick a team.", ["Red", "Blue"])
    label.text = f"{name} is on level {level} for team {color}"


easy_app.Button("Play", play)
label = easy_app.Label("")

easy_app.end()
```

{% hint style="info" %}
Check for `None`, which means the person clicked Cancel. Use `is None`, because 0 and "" are real answers.
{% endhint %}

![A message in the shopping list app](../../images/dialog.png)
