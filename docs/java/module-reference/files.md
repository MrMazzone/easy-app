# Files

## Opening a File

`EasyApp.askFile()`

Asks the person to choose a file from their computer. It returns an `EasyApp.OpenedFile`, or null for Cancel.

Add file types to limit the choices, like `EasyApp.askFile(".txt", ".csv")`.

| Method      | Description                                                             |
| ----------- | ----------------------------------------------------------------------- |
| `getName()` | The file's name.                                                        |
| `getText()` | The words in the file, as a String.                                     |
| `getData()` | Everything in the file, as a `byte[]`. Used for files that are not text. |

You can give the file to [`EasyApp.openImage()`](images.md) to show a picture the person picked.

## Saving a File

`EasyApp.saveFile(name, contents)`

Saves text to a file in the browser's Downloads folder.

## Example: A Notepad

```java
EasyApp.Button openButton = new EasyApp.Button("Open");
openButton.setGrid(0, 0);
EasyApp.Button saveButton = new EasyApp.Button("Save");
saveButton.setGrid(0, 1);

EasyApp.TextArea note = new EasyApp.TextArea();
note.setWidth(500);
note.setHeight(300);

openButton.setHandler(() -> {
    EasyApp.OpenedFile file = EasyApp.askFile(".txt");
    if (file != null) {
        note.setText(file.getText());
    }
});
saveButton.setHandler(() -> EasyApp.saveFile("note.txt", note.getText()));
```
