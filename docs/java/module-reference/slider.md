# Slider

`new EasyApp.Slider(start, end)`

A handle to slide between two numbers.

| Method                                  | Default | Description                                                          |
| --------------------------------------- | ------- | -------------------------------------------------------------------- |
| `setHandler(handler)`                   | None    | The code to run when the slider is moved.                            |
| `setValue(value)` / `getValue()`        | `start` | The number the slider is on, as a double.                            |
| `setStep(step)` / `getStep()`           | 1       | How much the number changes at a time.                               |
| `setRange(start, end)`                  |         | Changes the smallest and biggest numbers.                            |
| `getStart()`, `getEnd()`                |         | The smallest and biggest numbers.                                    |
| `setVertical(vertical)` / `isVertical()` | false  | true = Slides up and down.                                           |
| `setShowValue(showValue)`               | true    | false = Hide the number next to the slider.                          |
| `setEnabled(enabled)` / `isEnabled()`   | true    | false = Slider cannot be moved.                                      |

It also has the [layout](layout.md) and [style](colors-and-style.md) methods.

Example:

```java
new EasyApp.Canvas(300, 300);
EasyApp.Circle circle = new EasyApp.Circle(150, 150, 50);
circle.setColor("orange");

EasyApp.Slider sizeSlider = new EasyApp.Slider(10, 150);
sizeSlider.setValue(50);
sizeSlider.setWidth(300);
sizeSlider.setHandler(() -> circle.setRadius(sizeSlider.getValue()));
```

{% hint style="info" %}
For a whole number, use `(int) sizeSlider.getValue()`.
{% endhint %}
