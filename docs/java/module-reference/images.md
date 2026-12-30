# Images

`EasyApp.openImage(fileName)`

Used to open a picture so your app can use it. Easy App can open .png, .gif, .jpg, .webp, .bmp, and .svg pictures.

Give it one of these:

* The name of a file in the folder you run your program from: `"cat.png"`
* A public image link that starts with `http://` or `https://`
* A file from [`EasyApp.askFile()`](files.md)

A picture can go in a [Label](label.md), on a [Button](button.md), or on a [Canvas](canvas.md):

```java
EasyApp.ImageFile cat = EasyApp.openImage("cat.png");

EasyApp.Label picture = new EasyApp.Label(cat);
picture.setWidth(200);

EasyApp.Button button = new EasyApp.Button("Pet the cat");
button.setImage(cat);
button.setHeight(60);

new EasyApp.Canvas(400, 300);
new EasyApp.Image(200, 150, cat);
```

{% hint style="info" %}
For a `Label` or `Button`, set only the width or only the height and the picture keeps its shape. An `Image` on a canvas is always drawn at its real size.
{% endhint %}

{% hint style="warning" %}
The browser loads links from the internet, so your app needs an internet connection to show them.
{% endhint %}
