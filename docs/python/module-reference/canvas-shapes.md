# Canvas Shapes

Shapes are the same as in Easy Draw. Make a [Canvas](canvas.md) first, then draw on it.

The first shape in your code is at the bottom layer of the drawing. The last shape in your code is at the top.

## Properties Shapes Share

Every shape except `Line`, `Text`, and `Image` has these properties:

| Property       | Default Value     | Description                                                             |
| -------------- | ----------------- | ----------------------------------------------------------------------- |
| `color`        | "black"           | RGB tuple, hexadecimal color value, or string containing color name.    |
| `border_color` | None              | Color of the border.                                                    |
| `border_width` | 0                 | Size of the border in pixels.                                           |
| `dashes`       | None              | Size of the dashes for the border in pixels.                            |
| `visible`      | True              | <p>True = Shape can be seen.</p><p>False = Shape cannot be seen.</p>    |
| `canvas`       | The newest canvas | The Canvas to draw on. Can only be set when the shape is made.          |

## Rectangle

`Rectangle(xy, width, height)`

| Property | Default Value         | Description                                                           |
| -------- | --------------------- | --------------------------------------------------------------------- |
| `xy`     | REQUIRED (No default) | The x and y coordinate of the rectangle's top-left corner as a tuple. |
| `width`  | REQUIRED (No default) | The width of the rectangle in pixels.                                 |
| `height` | REQUIRED (No default) | The height of the rectangle in pixels.                                |

## Circle

`Circle(center_xy, radius)`

| Property    | Default Value         | Description                                              |
| ----------- | --------------------- | -------------------------------------------------------- |
| `center_xy` | REQUIRED (No default) | The x and y coordinate of the circle's center as a tuple. |
| `radius`    | REQUIRED (No default) | The distance from the center to the edge in pixels.      |

## Oval

`Oval(center_xy, width, height)`

| Property    | Default Value         | Description                                            |
| ----------- | --------------------- | ------------------------------------------------------ |
| `center_xy` | REQUIRED (No default) | The x and y coordinate of the oval's center as a tuple. |
| `width`     | REQUIRED (No default) | The width of the oval in pixels.                       |
| `height`    | REQUIRED (No default) | The height of the oval in pixels.                      |

## Regular Polygon

`RegPolygon(nsides, center_xy, radius)`

| Property    | Default Value         | Description                                                |
| ----------- | --------------------- | ---------------------------------------------------------- |
| `nsides`    | REQUIRED (No default) | The number of sides the polygon has.                       |
| `center_xy` | REQUIRED (No default) | The x and y coordinate of the polygon's center as a tuple. |
| `radius`    | REQUIRED (No default) | The distance in pixels from the center to any outer point. |

## Polygon

`Polygon(points_list)`

| Property      | Default Value         | Description                                                       |
| ------------- | --------------------- | ----------------------------------------------------------------- |
| `points_list` | REQUIRED (No default) | A list of x and y coordinates, like `[50, 210, 180, 250, 300, 210]`. |

## Line

`Line(xy1, xy2)`

| Property      | Default Value         | Description                                                    |
| ------------- | --------------------- | -------------------------------------------------------------- |
| `xy1`         | REQUIRED (No default) | The x and y coordinate of the start of the line as a tuple.    |
| `xy2`         | REQUIRED (No default) | The x and y coordinate of the end of the line as a tuple.      |
| `points_list` | None                  | Use instead of `xy1` and `xy2` to draw a line through many points. |
| `color`       | "black"               | The color of the line.                                         |
| `thickness`   | 5                     | The width of the line in pixels.                               |
| `dashes`      | None                  | Size of the dashes in pixels.                                  |
| `arrow_start` | False                 | Add an arrow to the start of the line.                         |
| `arrow_end`   | False                 | Add an arrow to the end of the line.                           |
| `style`       | "round"               | Use "cut" for square line ends.                                |

## Arc

`Arc(center_xy, width, height, sweep_angle)`

| Property      | Default Value         | Description                                             |
| ------------- | --------------------- | ------------------------------------------------------- |
| `center_xy`   | REQUIRED (No default) | The center of the oval used to make the arc as a tuple. |
| `width`       | REQUIRED (No default) | The width of the oval used to make the arc.             |
| `height`      | REQUIRED (No default) | The height of the oval used to make the arc.            |
| `sweep_angle` | REQUIRED (No default) | How much of the oval to show in degrees.                |
| `style`       | "pieslice"            | "pieslice", "chord", or "arc".                          |

## Text

`Text(center_xy, text)`

| Property        | Default Value         | Description                                                             |
| --------------- | --------------------- | ----------------------------------------------------------------------- |
| `center_xy`     | REQUIRED (No default) | The x and y coordinate of the center of the text as a tuple.            |
| `text`          | ""                    | The text to show.                                                       |
| `color`         | "black"               | The color of the text.                                                  |
| `font`          | "Arial"               | The font family. The font must be installed on the computer to be used. |
| `size`          | 16                    | The font size.                                                          |
| `bold`          | False                 | When set to True, it bolds the text.                                    |
| `italic`        | False                 | When set to True, it italicizes the text.                               |
| `underline`     | False                 | When set to True, it underlines the text.                               |
| `strikethrough` | False                 | When set to True, it strikes out the text.                              |

{% hint style="info" %}
`Text` is drawn on a canvas. To put words anywhere else in your app, use a [Label](label.md).
{% endhint %}

## Image

`Image(center_xy, image)`

| Property    | Default Value         | Description                                                    |
| ----------- | --------------------- | -------------------------------------------------------------- |
| `center_xy` | REQUIRED (No default) | The x and y coordinate of the center of the image as a tuple.  |
| `image`     | REQUIRED (No default) | A picture made with [`open_image()`](images.md).               |

## Example

```python
import easy_app

easy_app.load_app()

easy_app.Canvas(600, 400, color = "ivory")

easy_app.Rectangle(
    xy = (50, 50),
    width = 120,
    height = 80,
    color = (255, 0, 0),
    border_color = "black",
    border_width = 5
)
easy_app.Circle((300, 90), 50, color = "blue")
easy_app.Oval((480, 90), 160, 80, color = "green")
easy_app.RegPolygon(6, (110, 250), 60, color = "purple")
easy_app.Polygon([230, 300, 300, 200, 370, 300], color = "orange")
easy_app.Arc((480, 250), 120, 120, 270, color = "gold")
easy_app.Line((50, 350), (550, 350), arrow_end = True)
easy_app.Text((300, 375), "Every shape!", size = 20)

easy_app.end()
```

## Shape Methods

| Method                         | Description                                                                                 |
| ------------------------------ | ------------------------------------------------------------------------------------------- |
| `.rotate(angle)`               | Used to turn the shape clockwise in degrees. Negative numbers turn it the other way.        |
| `.set_property()`              | Used to change one or more properties.                                                      |
| `.event_setup(event, handler)` | Used to run a function when an [event](event-handling.md) happens to the shape.             |
| `.erase()`                     | Used to remove the shape from the canvas.                                                   |
| `.to_string()`                 | Used to get information about the shape as a string.                                        |

A Rectangle can also rotate around its top-left corner: `my_rectangle.rotate(45, from_top_left = True)`

## Changing Shapes

Properties can be changed directly. This is how shapes move.

```python
import easy_app

easy_app.load_app()

easy_app.Canvas(400, 400)
ball = easy_app.Circle((50, 200), 25, color = "red")


def move_ball():
    ball.center_xy = (ball.center_xy[0] + 20, 200)


easy_app.Button("Move", move_ball)

easy_app.end()
```
