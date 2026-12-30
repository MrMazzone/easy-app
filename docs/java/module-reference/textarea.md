# TextArea

`new EasyApp.TextArea()` or `new EasyApp.TextArea(text)`

A box to type many lines of text in.

| Method                                      | Default | Description                                                     |
| ------------------------------------------- | ------- | --------------------------------------------------------------- |
| `setText(text)` / `getText()`               | ""      | The text in the box. Lines are separated by `"\n"`.             |
| `setHandler(handler)`                       | None    | The code to run every time the text is changed by typing.       |
| `setPlaceholder(text)` / `getPlaceholder()` | ""      | A gray hint that shows while the box is empty.                  |
| `setEnabled(enabled)` / `isEnabled()`       | true    | false = Text cannot be typed. Your program can still change it. |
| `append(text)`                              |         | Used to add text to the end, like for a log or a chat.          |
| `clear()`                                   |         | Used to empty the box.                                          |

It also has the [layout](layout.md) and [style](colors-and-style.md) methods.

Example:

```java
EasyApp.TextArea story = new EasyApp.TextArea();
story.setPlaceholder("Write your story here");
story.setWidth(400);
story.setHeight(200);

EasyApp.Label count = new EasyApp.Label("0 letters");
story.setHandler(() -> count.setText(story.getText().length() + " letters"));
```
