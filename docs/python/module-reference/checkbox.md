# CheckBox

`CheckBox(text)`

A box that is checked or not checked.

| Property  | Default Value | Description                                                         |
| --------- | ------------- | ------------------------------------------------------------------- |
| `text`    | ""            | The words next to the box.                                          |
| `handler` | None          | The name of the function to run when the box is checked or unchecked. |
| `checked` | False         | <p>True = Box is checked.</p><p>False = Box is not checked.</p>     |
| `enabled` | True          | False = Box cannot be changed.                                      |

It also has the [layout](layout.md) and [style](colors-and-style.md) properties.

Example:

```python
import easy_app

easy_app.load_app("Pizza")


def update_price():
    price = 10
    if cheese.checked:
        price = price + 2
    if olives.checked:
        price = price + 1
    total.text = "Total: $" + str(price)


cheese = easy_app.CheckBox("Extra cheese ($2)", update_price)
olives = easy_app.CheckBox("Olives ($1)", update_price)
total = easy_app.Label("Total: $10", size = 20)

easy_app.end()
```
