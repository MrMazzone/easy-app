# Layout

You do not have to place every widget yourself. Make widgets in the order you want to see them.

## Stacking

Widgets stack from top to bottom.

```python
import easy_app

easy_app.load_app()

easy_app.Label("First")
easy_app.Label("Second")
easy_app.Label("Third")

easy_app.end()
```

## Rows and Columns

To put widgets side by side, give them a `row` and a `column`. Both start counting at 0.

|           | `column = 0` | `column = 1` |
| --------- | ------------ | ------------ |
| `row = 0` | Name:        | a text box   |
| `row = 1` | Email:       | a text box   |

```python
import easy_app

easy_app.load_app()

easy_app.Label("Sign Up", size = 24)

easy_app.Label("Name:", row = 0, column = 0)
name_box = easy_app.TextBox(row = 0, column = 1)

easy_app.Label("Email:", row = 1, column = 0)
email_box = easy_app.TextBox(row = 1, column = 1)

easy_app.Button("Sign Up")

easy_app.end()
```

Widgets with a row or column share one grid. The grid sits in the stack where its first widget was made. In the example above, the title is above the grid and the button is below it.

If you want more than one grid, put each one in its own [Frame](frame.md).

## Loops Make Great Grids

```python
import easy_app

easy_app.load_app("Keypad")

display = easy_app.Label("", size = 24)


def press(number):
    display.text = display.text + str(number)


for number in range(9):
    easy_app.Button(
        str(number + 1),
        lambda number = number: press(number + 1),
        row = number // 3,
        column = number % 3,
        width = 60
    )

easy_app.end()
```

{% hint style="info" %}
`lambda number = number:` gives each button its own copy of the number. Without it, every button would use the last number of the loop.
{% endhint %}

## Layout Properties

Every widget has these properties:

| Property      | Default Value     | Description                                                                          |
| ------------- | ----------------- | ------------------------------------------------------------------------------------ |
| `row`         | None              | The row of the grid, starting at 0.                                                  |
| `column`      | None              | The column of the grid, starting at 0.                                               |
| `row_span`    | 1                 | How many rows the widget covers.                                                     |
| `column_span` | 1                 | How many columns the widget covers.                                                  |
| `align`       | The app's `align` | "left", "center", or "right" in its space, or "stretch" to fill the space.           |
| `width`       | None              | The width of the widget in pixels. None = Just big enough.                           |
| `height`      | None              | The height of the widget in pixels. None = Just big enough.                          |
| `visible`     | True              | <p>True = Widget can be seen.</p><p>False = Widget cannot be seen and takes up no space.</p> |
| `frame`       | None              | The [Frame](frame.md) to put the widget in. Can only be set when the widget is made. |

## Making Screens

To make an app with more than one screen, put each screen in a frame. Show one frame and hide the others.

```python
import easy_app

easy_app.load_app("Two Screens")

menu = easy_app.Frame()
game = easy_app.Frame(visible = False)


def play():
    menu.visible = False
    game.visible = True


def go_back():
    game.visible = False
    menu.visible = True


easy_app.Label("Main Menu", frame = menu, size = 24)
easy_app.Button("Play", play, frame = menu)

easy_app.Label("The game goes here", frame = game)
easy_app.Button("Back", go_back, frame = game)

easy_app.end()
```
