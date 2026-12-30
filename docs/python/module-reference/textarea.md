# TextArea

`TextArea()`

A box to type many lines of text in.

| Property      | Default Value | Description                                                          |
| ------------- | ------------- | -------------------------------------------------------------------- |
| `text`        | ""            | The text in the box. Lines are separated by `"\n"`.                  |
| `handler`     | None          | The name of the function to run every time the text is changed by typing. |
| `placeholder` | ""            | A gray hint that shows while the box is empty.                       |
| `enabled`     | True          | False = Text cannot be typed. Your program can still change it.      |

It also has the [layout](layout.md) and [style](colors-and-style.md) properties.

| Method          | Description                                            |
| --------------- | ------------------------------------------------------ |
| `.append(text)` | Used to add text to the end, like for a log or a chat. |
| `.clear()`      | Used to empty the box.                                 |

Example:

```python
import easy_app

easy_app.load_app("Word Counter")


def count_words():
    words = story.text.split()
    count.text = str(len(words)) + " words"


story = easy_app.TextArea(
    handler = count_words,
    placeholder = "Write your story here",
    width = 400,
    height = 200
)
count = easy_app.Label("0 words")

easy_app.end()
```
