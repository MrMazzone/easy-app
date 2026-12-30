# RadioButtons

`RadioButtons(options)`

A group of choices where only one can be picked. One `RadioButtons` object makes the whole group.

| Property         | Default Value         | Description                                                     |
| ---------------- | --------------------- | --------------------------------------------------------------- |
| `options`        | REQUIRED (No default) | A list of the choices.                                          |
| `handler`        | None                  | The name of the function to run when a choice is picked.        |
| `selected`       | None                  | The choice that is picked. None = Nothing is picked.            |
| `selected_index` | None                  | The position of the picked choice, starting at 0. Cannot be set. |
| `enabled`        | True                  | False = Choice cannot be changed.                               |

It also has the [layout](layout.md) and [style](colors-and-style.md) properties.

Example:

```python
import easy_app

easy_app.load_app("Quiz")

easy_app.Label("What is the capital of Rhode Island?")
answers = easy_app.RadioButtons(["Newport", "Providence", "Warwick"])


def check_answer():
    if answers.selected == "Providence":
        result.text = "Correct!"
    else:
        result.text = "Try again."


easy_app.Button("Check", check_answer)
result = easy_app.Label("")

easy_app.end()
```
