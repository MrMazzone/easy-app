# Frame

`new EasyApp.Frame()`

A box that holds other widgets. Every frame has its own stack and its own grid.

| Method                                 | Default | Description                                                                                       |
| -------------------------------------- | ------- | ------------------------------------------------------------------------------------------------- |
| `add(widget, widget, ...)`             |         | Used to put widgets in the frame, in order.                                                               |
| `setPadding(pixels)`                   |         | The space inside the frame's edge. It starts as 10 with a border or background color, or else 0.  |
| `setSpacing(pixels)` / `getSpacing()`  | 10      | The space between the widgets inside.                                                             |

It also has the [layout](layout.md) and [style](colors-and-style.md) methods.

Example:

```java
EasyApp.Frame left = new EasyApp.Frame();
left.setGrid(0, 0);
left.setBackgroundColor("light yellow");
left.add(new EasyApp.Label("Pick a color"));
left.add(new EasyApp.Button("Red"));
left.add(new EasyApp.Button("Blue"));

EasyApp.Frame right = new EasyApp.Frame();
right.setGrid(0, 1);
right.setBorderColor("gray");
right.add(new EasyApp.Label("Pick a size"), new EasyApp.RadioButtons("Small", "Medium", "Large"));
```

{% hint style="info" %}
Hiding a frame with `setVisible(false)` or erasing it with `erase()` does the same to everything inside it. That is how you make an app with [more than one screen](layout.md#making-screens).
{% endhint %}
