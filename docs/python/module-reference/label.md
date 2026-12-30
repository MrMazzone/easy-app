# Label

`Label(text)`

Shows words or a picture.

| Property | Default Value | Description                                                                                    |
| -------- | ------------- | ---------------------------------------------------------------------------------------------- |
| `text`   | ""            | The text to show. Use `"\n"` for a new line.                                                    |
| `image`  | None          | A picture made with [`open_image()`](images.md). Set `width` or `height` to change its size.   |

It also has the [layout](layout.md) and [style](colors-and-style.md) properties.

Example:

```python
import easy_app

easy_app.load_app()

title = easy_app.Label(
    "Score: 0",
    size = 24,           # Optional Property
    bold = True          # Optional Property
)
title.text = "Score: 10"

easy_app.end()
```

{% hint style="info" %}
Change a label's `text` to show the answer to something. You do not need to make a new label every time.
{% endhint %}
