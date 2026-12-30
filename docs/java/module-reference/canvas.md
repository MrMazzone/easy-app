# Canvas

`new EasyApp.Canvas(width, height)` or `new EasyApp.Canvas(width, height, color)`

A place to draw, animate, and make games. It works just like Easy Draw's canvas, but it can be any size and it has no grid or color picker around it. `new EasyApp.Canvas()` is 600 x 600.

| Method                                           | Default | Description                                                                     |
| ------------------------------------------------ | ------- | ------------------------------------------------------------------------------- |
| `setColor(color)` / `setColor(r, g, b)`          | "white" | The background color of the canvas.                                             |
| `setWidth(width)`, `setHeight(height)`           | 600     | The size of the canvas in pixels.                                               |
| `setBorderColor(color)`, `setBorderWidth(width)` | None    | The border around the canvas.                                                   |
| `add(shape, shape, ...)`                         |         | Used to move shapes to this canvas from a different one.                        |
| `eventSetup(event, handler)`                     |         | Used to setup an [event](event-handling.md) for the entire canvas.              |
| `clear()`                                        |         | Used to erase every shape on the canvas.                                        |
| `save(name)`                                     |         | Used to save the canvas as a PNG file in the folder you run your program from.  |

It also has the [layout](layout.md) methods.

Example:

```java
EasyApp.Canvas canvas = new EasyApp.Canvas(800, 400, "sky blue");

EasyApp.Circle sun = new EasyApp.Circle(700, 80, 50);
sun.setColor("yellow");

EasyApp.Rectangle grass = new EasyApp.Rectangle(0, 300, 800, 100);
grass.setColor("green");
```

The coordinate system origin (0, 0) is the top-left corner of the canvas. As x increases, objects move right. As y increases, objects move down.

See [Canvas Shapes](canvas-shapes.md) for everything you can draw.

{% hint style="info" %}
Use `EasyApp.setAppPadding(0)` to let the canvas touch the edges of the page.
{% endhint %}

## More Than One Canvas

Shapes go on the newest canvas. Use `add()` to move a shape to a different one.

```java
EasyApp.Canvas game = new EasyApp.Canvas(400, 400, "black");
EasyApp.Canvas map = new EasyApp.Canvas(150, 150, "gray");

EasyApp.Circle dot = new EasyApp.Circle(75, 75, 5);          // On map, the newest

EasyApp.Circle player = new EasyApp.Circle(200, 200, 20);
player.setColor("red");
game.add(player);                                            // On game
```

## Using Easy Draw Code

Easy Draw's canvas methods work here too, and use the newest canvas: `EasyApp.setCanvasColor(color)`, `EasyApp.canvasEventSetup(event, handler)`, and `EasyApp.saveCanvas(name)`.

To turn an Easy Draw program into an Easy App program:

1. Change `EasyDraw` to `EasyApp` everywhere.
2. Change `loadCanvas()` to `loadApp()`, and add `new EasyApp.Canvas();` on the next line.
