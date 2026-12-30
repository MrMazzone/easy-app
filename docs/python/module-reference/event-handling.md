# Event Handling

## Handlers

Most widgets have a `handler`: a function that runs when the person uses the widget.

| Widget                   | Its handler runs when...      |
| ------------------------ | ----------------------------- |
| `Button`                 | It is clicked.                |
| `TextBox`, `TextArea`    | The text is changed by typing. |
| `CheckBox`               | It is checked or unchecked.   |
| `RadioButtons`, `Dropdown` | A choice is picked.         |
| `ListBox`                | An item is selected.          |
| `Slider`                 | It is moved.                  |

A handler only runs when the person changes the widget. It does not run when your code does, like with `slider.value = 5`.

Handlers run one at a time, in the order things happen. While a handler is running, other clicks wait their turn, so keep handlers quick. To do something again and again, use a [timer](timers-and-animation.md) instead of a long loop.

## Other Events

To react to anything else, use `.event_setup(event, handler)`. It works on three things:

* A widget or shape: `ball.event_setup("<Button-1>", click_ball)`
* A whole canvas: `canvas.event_setup("<Up>", move_up)`
* The whole app: `easy_app.app_event_setup("<Return>", check_answer)`

```python
import easy_app

easy_app.load_app()

canvas = easy_app.Canvas(500, 500, color = "black")
player = easy_app.Rectangle((230, 230), 40, 40, color = "lime")


def move_left():
    player.xy = (player.xy[0] - 10, player.xy[1])


def move_right():
    player.xy = (player.xy[0] + 10, player.xy[1])


def jump_to_mouse(event):
    player.xy = (event.x, event.y)


canvas.event_setup("<Left>", move_left)
canvas.event_setup("<Right>", move_right)
canvas.event_setup("<Button-1>", jump_to_mouse)

easy_app.end()
```

A handler can have an `event` parameter or no parameters at all. Use `event` when you need to know something about what happened, like where the mouse was.

{% hint style="info" %}
Keys for a canvas work anywhere on the page, except while the keyboard is in a text box or another input. That way typing a name does not move your player.
{% endhint %}

## Events List

The event names are the same as in Easy Draw and Tkinter.

| Event                | When it happens                                                                       |
| -------------------- | ------------------------------------------------------------------------------------- |
| `<Button-1>`         | The left mouse button is pressed. 2 is the middle button and 3 is the right button.   |
| `<ButtonRelease-1>`  | The left mouse button is let go.                                                      |
| `<Double-Button-1>`  | A double click.                                                                       |
| `<B1-Motion>`        | The mouse is dragged with the left button down.                                       |
| `<Motion>`           | The mouse moves.                                                                      |
| `<Enter>`, `<Leave>` | The mouse goes over the object, or leaves it.                                         |
| `<MouseWheel>`       | The mouse wheel is turned.                                                            |
| `<Key>`              | Any key is pressed.                                                                   |
| `a`                  | The a key is pressed. This works for most letters, numbers, and symbols.              |
| `<Up>`               | The up arrow is pressed. Also `<Down>`, `<Left>`, and `<Right>`.                      |
| `<space>`, `<Return>` | The space bar or the Enter key is pressed. Also `<Escape>`, `<Tab>`, `<BackSpace>`, `<Delete>`, and `<F1>` to `<F12>`. |
| `<Shift-Up>`         | A key is pressed with Shift down. Also `Control` and `Alt`.                           |
| `<KeyRelease>`       | Any key is let go. Add a name for one key, like `<KeyRelease-Up>`.                    |
| `<FocusIn>`, `<FocusOut>` | The keyboard moves into or out of the widget.                                    |

{% hint style="warning" %}
`<Enter>` is the mouse going over something. The Enter key is `<Return>`.
{% endhint %}

## Event Properties

| Property           | Description                                                                        |
| ------------------ | ---------------------------------------------------------------------------------- |
| `x`, `y`           | The mouse position on the canvas or widget, in pixels.                             |
| `x_root`, `y_root` | The mouse position on the screen, in pixels.                                       |
| `char`             | The character typed, as a string.                                                  |
| `keysym`           | The name of the key, like `"a"`, `"Up"`, or `"space"`.                             |
| `keycode`          | The number of the key.                                                             |
| `num`              | The mouse button number.                                                           |
| `delta`            | How far the mouse wheel moved.                                                     |
| `type`             | The type of event, like `"ButtonPress"` or `"KeyPress"`.                           |
| `widget`           | The widget or shape the event happened to. None for events from `app_event_setup()`. |

## Dragging a Shape

```python
import easy_app

easy_app.load_app()

easy_app.Canvas(500, 500)
piece = easy_app.Circle((250, 250), 40, color = "blue")


def drag(event):
    piece.center_xy = (event.x, event.y)


piece.event_setup("<B1-Motion>", drag)

easy_app.end()
```
