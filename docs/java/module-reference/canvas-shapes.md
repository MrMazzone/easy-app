# Canvas Shapes

Shapes are the same as in Easy Draw. Make a [Canvas](canvas.md) first, then draw on it.

The first shape in your code is at the bottom layer of the drawing. The last shape in your code is at the top.

## Setters Shapes Share

These work on every shape except `Line`, `Text`, and `Image`:

| Setter                                              | Default | Description                                                            |
| --------------------------------------------------- | ------- | ---------------------------------------------------------------------- |
| `setColor(color)` / `setColor(r, g, b)`             | "black" | The color of the shape.                                                |
| `setBorderColor(color)` / `setBorderColor(r, g, b)` | null    | Color of the border. Use `null` for no border.                         |
| `setBorderWidth(width)`                             | 0       | Size of the border in pixels.                                          |
| `setDashes(size)`                                   | 0       | Size of the dashes for the border in pixels. Use 0 for a solid border. |

These work on every shape:

| Method                       | Description                                                                         |
| ---------------------------- | ----------------------------------------------------------------------------------- |
| `rotate(angle)`              | Used to turn the shape clockwise in degrees. Negative numbers turn it the other way. |
| `setAngle(angle)` / `getAngle()` | How far the shape is turned.                                                    |
| `setVisible(visible)` / `isVisible()` | true = Shape can be seen. false = Shape cannot be seen.                    |
| `eventSetup(event, handler)` | Used to run code when an [event](event-handling.md) happens to the shape.           |
| `erase()`                    | Used to remove the shape from the canvas.                                           |
| `toString()`                 | Used to get information about the shape as a String.                                |

## Shapes

| Shape                                                          | What it can change (each has a getter too)                                              |
| -------------------------------------------------------------- | --------------------------------------------------------------------------------------- |
| `new EasyApp.Rectangle(x, y, width, height)`                   | `setXY(x, y)`, `setX(x)`, `setY(y)`, `setWidth(width)`, `setHeight(height)`             |
| `new EasyApp.Circle(centerX, centerY, radius)`                 | `setCenter(x, y)`, `setRadius(radius)`                                                  |
| `new EasyApp.Oval(centerX, centerY, width, height)`            | `setCenter(x, y)`, `setWidth(width)`, `setHeight(height)`                               |
| `new EasyApp.RegPolygon(nsides, centerX, centerY, radius)`     | `setNsides(nsides)`, `setCenter(x, y)`, `setRadius(radius)`                             |
| `new EasyApp.Polygon(x1, y1, x2, y2, x3, y3, ...)`             | `setPoints(x1, y1, ...)`                                                                |
| `new EasyApp.Line(x1, y1, x2, y2, ...)`                        | `setPoints(x1, y1, ...)`, `setColor(color)`, `setThickness(pixels)`, `setDashes(size)`, `setArrowStart(true)`, `setArrowEnd(true)`, `setStyle("cut")` |
| `new EasyApp.Arc(centerX, centerY, width, height, sweepAngle)` | `setCenter(x, y)`, `setWidth(width)`, `setHeight(height)`, `setSweepAngle(angle)`, `setStyle("chord")` |
| `new EasyApp.Text(centerX, centerY, text)`                     | `setCenter(x, y)`, `setText(text)`, `setColor(color)`, `setFont(font)`, `setSize(size)`, `setBold(true)`, `setItalic(true)`, `setUnderline(true)`, `setStrikethrough(true)` |
| `new EasyApp.Image(centerX, centerY, fileName)`                | `setCenter(x, y)`, `setImage(image)`                                                    |

Get the center with `getCenterX()` and `getCenterY()`.

An Arc's style is "pieslice", "chord", or "arc". A Line's style is "round" or "cut".

A Rectangle can also rotate around its top-left corner: `myRectangle.rotate(45, true)`

{% hint style="info" %}
`Text` is drawn on a canvas. To put words anywhere else in your app, use a [Label](label.md).
{% endhint %}

## Example

```java
new EasyApp.Canvas(600, 400, "ivory");

EasyApp.Rectangle rectangle = new EasyApp.Rectangle(50, 50, 120, 80);
rectangle.setColor(255, 0, 0);
rectangle.setBorderColor("black");
rectangle.setBorderWidth(5);

EasyApp.Circle circle = new EasyApp.Circle(300, 90, 50);
circle.setColor("blue");

EasyApp.Oval oval = new EasyApp.Oval(480, 90, 160, 80);
oval.setColor("green");

EasyApp.RegPolygon hexagon = new EasyApp.RegPolygon(6, 110, 250, 60);
hexagon.setColor("purple");

EasyApp.Polygon triangle = new EasyApp.Polygon(230, 300, 300, 200, 370, 300);
triangle.setColor("orange");

EasyApp.Arc arc = new EasyApp.Arc(480, 250, 120, 120, 270);
arc.setColor("gold");

EasyApp.Line line = new EasyApp.Line(50, 350, 550, 350);
line.setArrowEnd(true);

EasyApp.Text words = new EasyApp.Text(300, 375, "Every shape!");
words.setSize(20);
```

## Moving Shapes

```java
new EasyApp.Canvas(400, 400);
EasyApp.Circle ball = new EasyApp.Circle(50, 200, 25);
ball.setColor("red");

new EasyApp.Button("Move", () -> ball.setCenter(ball.getCenterX() + 20, 200));
```
