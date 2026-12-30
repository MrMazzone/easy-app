# Canvas

`Canvas(width, height)`

A place to draw, animate, and make games. It works just like Easy Draw's canvas, but it can be any size and it has no grid or color picker around it.

| Property       | Default Value | Description                                            |
| -------------- | ------------- | ------------------------------------------------------ |
| `width`        | 600           | The width of the canvas in pixels.                     |
| `height`       | 600           | The height of the canvas in pixels.                    |
| `color`        | "white"       | The background color of the canvas.                    |
| `border_color` | None          | Color of the border.                                   |
| `border_width` | 0             | Size of the border in pixels.                          |

It also has the [layout](layout.md) properties.

| Method                         | Description                                                                 |
| ------------------------------ | --------------------------------------------------------------------------- |
| `.event_setup(event, handler)` | Used to setup an [event](event-handling.md) for the entire canvas.          |
| `.clear()`                     | Used to erase every shape on the canvas.                                    |
| `.save(name)`                  | Used to save the canvas as a PNG file in the same folder as your program.   |

Example:

```python
import easy_app

easy_app.load_app()

canvas = easy_app.Canvas(
    width = 800,
    height = 400,
    color = "sky blue"
)

sun = easy_app.Circle(
    center_xy = (700, 80),
    radius = 50,
    color = "yellow"
)
grass = easy_app.Rectangle(
    xy = (0, 300),
    width = 800,
    height = 100,
    color = "green"
)

easy_app.end()
```

The coordinate system origin (0, 0) is the top-left corner of the canvas. As x increases, objects move right. As y increases, objects move down.

See [Canvas Shapes](canvas-shapes.md) for everything you can draw.

## Filling the Whole Page

Use `padding = 0` to let the canvas touch the edges of the page.

```python
import easy_app

easy_app.load_app("Space", "black", padding = 0)

easy_app.Canvas(1000, 700, color = "black")
easy_app.Circle((500, 350), 40, color = "white")

easy_app.end()
```

## More Than One Canvas

Shapes go on the newest canvas. To pick a different one, use the shape's `canvas` property.

```python
import easy_app

easy_app.load_app()

game = easy_app.Canvas(400, 400, color = "black")
map_canvas = easy_app.Canvas(150, 150, color = "gray")

easy_app.Circle((75, 75), 5, color = "red")                       # On map_canvas, the newest
easy_app.Circle((200, 200), 20, color = "red", canvas = game)     # On game

easy_app.end()
```

## Using Easy Draw Code

Easy Draw's canvas functions work here too, and use the newest canvas: `set_canvas_color(color)`, `canvas_event_setup(event, handler)`, and `save_canvas(name)`.

To turn an Easy Draw program into an Easy App program:

1. Change `easy_draw` to `easy_app` everywhere.
2. Change `load_canvas()` to `load_app()`, and add `easy_app.Canvas(600, 600)` on the next line.
