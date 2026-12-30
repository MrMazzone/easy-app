# Dropdown

`Dropdown(options)`

A menu of choices where only one can be picked. It takes up less space than [RadioButtons](radiobuttons.md).

| Property         | Default Value         | Description                                                     |
| ---------------- | --------------------- | --------------------------------------------------------------- |
| `options`        | REQUIRED (No default) | A list of the choices.                                          |
| `handler`        | None                  | The name of the function to run when a choice is picked.        |
| `selected`       | None                  | The choice that is picked. None = Nothing is picked yet.        |
| `selected_index` | None                  | The position of the picked choice, starting at 0. Cannot be set. |
| `placeholder`    | "Choose..."           | The words to show before a choice is picked.                    |
| `enabled`        | True                  | False = Choice cannot be changed.                               |

It also has the [layout](layout.md) and [style](colors-and-style.md) properties.

Example:

```python
import easy_app

easy_app.load_app()


def change_size():
    message.size = sizes.selected


sizes = easy_app.Dropdown([12, 18, 24, 36], change_size, selected = 18)
message = easy_app.Label("Look at me!", size = 18)

easy_app.end()
```

{% hint style="info" %}
The choices keep their type. If the options are numbers, then `selected` is a number too.
{% endhint %}
