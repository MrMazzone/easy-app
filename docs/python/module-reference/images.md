# Images

`open_image(file_name)`

Used to open a picture so your app can use it. Easy App can open .png, .gif, .jpg, .webp, .bmp, and .svg pictures.

Give it one of these:

* The name of a file in the same folder as your program: `"cat.png"`
* A public image link that starts with `http://` or `https://`
* A file from [`ask_file()`](files.md)

A picture can go in a [Label](label.md), on a [Button](button.md), or on a [Canvas](canvas.md):

```python
import easy_app

easy_app.load_app()

cat = easy_app.open_image("cat.png")

easy_app.Label(image = cat, width = 200)
easy_app.Button("Pet the cat", image = cat, height = 60)

easy_app.Canvas(400, 300)
easy_app.Image(
    center_xy = (200, 150),
    image = cat
)

easy_app.end()
```

{% hint style="info" %}
For a `Label` or `Button`, set only the `width` or only the `height` and the picture keeps its shape. An `Image` on a canvas is always drawn at its real size.
{% endhint %}

{% hint style="warning" %}
The browser loads links from the internet, so your app needs an internet connection to show them.
{% endhint %}
