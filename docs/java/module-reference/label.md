# Label

`new EasyApp.Label(text)`

Shows words or a picture.

| Method                              | Description                                                                                        |
| ----------------------------------- | -------------------------------------------------------------------------------------------------- |
| `setText(text)` / `getText()`       | The text to show. Use `"\n"` for a new line.                                                        |
| `setImage(image)` / `getImage()`    | A picture made with [`EasyApp.openImage()`](images.md). Use `setWidth()` or `setHeight()` to change its size. |

It also has the [layout](layout.md) and [style](colors-and-style.md) methods.

Example:

```java
EasyApp.Label title = new EasyApp.Label("Score: 0");
title.setSize(24);
title.setBold(true);
title.setText("Score: 10");
```

{% hint style="info" %}
Use `setText()` to show the answer to something. You do not need to make a new label every time.
{% endhint %}
