# Event Handling

## Handlers

Most widgets have a `setHandler()` method. The handler is the code that runs when the person uses the widget. It goes after an arrow (`->`).

```java
EasyApp.CheckBox lights = new EasyApp.CheckBox("Lights on");
EasyApp.Label room = new EasyApp.Label("It is dark.");

lights.setHandler(() -> {
    if (lights.isChecked()) {
        room.setText("It is bright!");
    } else {
        room.setText("It is dark.");
    }
});
```

| Widget                     | Its handler runs when...       |
| -------------------------- | ------------------------------ |
| `Button`                   | It is clicked.                 |
| `TextBox`, `TextArea`      | The text is changed by typing. |
| `CheckBox`                 | It is checked or unchecked.    |
| `RadioButtons`, `Dropdown` | A choice is picked.            |
| `ListBox`                  | An item is selected.           |
| `Slider`                   | It is moved.                   |

A handler only runs when the person changes the widget. It does not run when your code does, like with `slider.setValue(5)`.

Handlers run one at a time, in the order things happen. While a handler is running, other clicks wait their turn, so keep handlers quick. To do something again and again, use a [timer](timers-and-animation.md) instead of a long loop.

## Other Events

To react to anything else, use `eventSetup(event, handler)`. It works on three things:

* A widget or shape: `ball.eventSetup("<Button-1>", () -> clickBall())`
* A whole canvas: `canvas.eventSetup("<Up>", () -> moveUp())`
* The whole app: `EasyApp.appEventSetup("<Return>", () -> checkAnswer())`

```java
EasyApp.Canvas canvas = new EasyApp.Canvas(500, 500, "black");
EasyApp.Rectangle player = new EasyApp.Rectangle(230, 230, 40, 40);
player.setColor("lime");

canvas.eventSetup("<Left>", () -> player.setX(player.getX() - 10));
canvas.eventSetup("<Right>", () -> player.setX(player.getX() + 10));
canvas.eventSetup("<Button-1>", event -> player.setXY(event.x, event.y));
```

Use `event ->` when you need to know something about what happened, like where the mouse was. Use `() ->` when you do not.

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

## Event Variables

An event is an `EasyApp.Event` object with these variables:

| Variable         | Type   | Description                                                                       |
| ---------------- | ------ | --------------------------------------------------------------------------------- |
| `x`, `y`         | int    | The mouse position on the canvas or widget, in pixels.                            |
| `xRoot`, `yRoot` | int    | The mouse position on the screen, in pixels.                                      |
| `character`      | String | The character typed.                                                              |
| `keysym`         | String | The name of the key, like `"a"`, `"Up"`, or `"space"`.                            |
| `keycode`        | int    | The number of the key.                                                            |
| `num`            | int    | The mouse button number.                                                          |
| `delta`          | int    | How far the mouse wheel moved.                                                    |
| `type`           | String | The type of event, like `"ButtonPress"` or `"KeyPress"`.                          |
| `widget`         | Object | The widget or shape the event happened to. null for events from `appEventSetup()`. |

## Dragging a Shape

```java
new EasyApp.Canvas(500, 500);
EasyApp.Circle piece = new EasyApp.Circle(250, 250, 40);
piece.setColor("blue");

piece.eventSetup("<B1-Motion>", event -> piece.setCenter(event.x, event.y));
```
