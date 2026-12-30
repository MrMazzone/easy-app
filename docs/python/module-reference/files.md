# Files

## Opening a File

`ask_file(text, title)`

Asks the person to choose a file from their computer. It returns the file, or None for Cancel.

Use `file_types` to limit the choices, like `file_types = [".txt", ".csv"]`.

The file has these properties:

| Property | Description                                                  |
| -------- | ------------------------------------------------------------ |
| `name`   | The file's name.                                             |
| `text`   | The words in the file, as a string.                          |
| `data`   | Everything in the file, as bytes. Used for files that are not text. |

You can give the file to [`open_image()`](images.md) to show a picture the person picked.

## Saving a File

`save_file(name, contents)`

Saves a file to the browser's Downloads folder.

## Example: A Notepad

```python
import easy_app

easy_app.load_app("Notepad")


def open_note():
    file = easy_app.ask_file("Choose a note.", file_types = [".txt"])
    if file is not None:
        note.text = file.text


def save_note():
    easy_app.save_file("note.txt", note.text)


easy_app.Button("Open", open_note, row = 0, column = 0)
easy_app.Button("Save", save_note, row = 0, column = 1)
note = easy_app.TextArea(width = 500, height = 300)

easy_app.end()
```

## Files Next to Your Program

To remember something between runs, like a high score, use Python's `open()`. It saves in the folder you run your program from.

```python
import easy_app

easy_app.load_app()

try:
    with open("high_score.txt") as file:
        high_score = int(file.read())
except FileNotFoundError:
    high_score = 0


def beat_it():
    global high_score
    high_score = high_score + 1
    label.text = "High score: " + str(high_score)
    with open("high_score.txt", "w") as file:
        file.write(str(high_score))


label = easy_app.Label("High score: " + str(high_score), size = 20)
easy_app.Button("Beat the High Score", beat_it)

easy_app.end()
```
