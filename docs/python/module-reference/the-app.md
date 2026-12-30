# The App

## Loading the App

`load_app()`

Every Easy App program must start with this function call. It opens your app in your web browser.

| Property           | Default Value | Description                                                                                         |
| ------------------ | ------------- | --------------------------------------------------------------------------------------------------- |
| `title`            | "Easy App"    | The name on the browser tab.                                                                        |
| `background_color` | "white"       | The color of the page.                                                                              |
| `align`            | "center"      | Where widgets sit on the page: "left", "center", "right", or "stretch".                             |
| `padding`          | 20            | The space around the edge of the page in pixels. Use 0 to let a canvas touch the edges.             |
| `spacing`          | 10            | The space between widgets in pixels.                                                                |
| `port`             | 8800          | The port for your app, which opens at <http://localhost:8800/>. If it is busy, Easy App tries the next one. |
| `open_browser`     | True          | Set to `False` if you want to open the page in your browser yourself.                               |

Example:

```python
import easy_app

easy_app.load_app(
    title = "Quiz Game",
    background_color = "light blue",
    align = "left"
)

easy_app.Label("Welcome to the quiz!", size = 24)

easy_app.end()
```

## Changing the Title and Color

`set_title(title)` and `set_app_color(color)`

Used to change the browser tab's name and the page's color at any point in the program.

```python
easy_app.set_title("Level 2")
easy_app.set_app_color((255, 230, 200))
```

## Ending the Program

`end()`

Every Easy App program must end with this function call. It keeps your program running so the browser can send it clicks and key presses, and it starts your [timers](timers-and-animation.md).

Closing the browser tab (or pressing Ctrl+C) stops your program.

To print the finished page's HTML code, use `easy_app.end(print_html = True)`.

## Closing the App with Code

`close()`

Used to stop the program from inside a handler.

```python
import easy_app

easy_app.load_app()


def quit_app():
    if easy_app.ask_yes_no("Are you sure you want to quit?"):
        easy_app.close()


easy_app.Button("Quit", quit_app)

easy_app.end()
```

The page stays open in the browser, but the app stops working.

## When Something Goes Wrong

If Easy App finds a mistake, like a property that does not exist, it raises an `EasyAppError` that says how to fix it.

If a handler has an error, Python prints it in the terminal and your app keeps running. **Check the terminal when a button seems to do nothing.**
