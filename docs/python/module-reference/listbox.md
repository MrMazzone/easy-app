# ListBox

`ListBox(items)`

Shows a list of items. One item can be selected.

| Property         | Default Value | Description                                                      |
| ---------------- | ------------- | ---------------------------------------------------------------- |
| `items`          | An empty list | The items to show. Use it like any other Python list.            |
| `handler`        | None          | The name of the function to run when an item is selected.        |
| `selected`       | None          | The item that is selected. None = Nothing is selected.           |
| `selected_index` | None          | The position of the selected item, starting at 0. Cannot be set. |
| `enabled`        | True          | False = Selection cannot be changed.                             |

It also has the [layout](layout.md) and [style](colors-and-style.md) properties.

| Method               | Description                                                                       |
| -------------------- | --------------------------------------------------------------------------------- |
| `.add(item)`         | Used to add an item to the end of the list.                                       |
| `.remove_selected()` | Used to remove the selected item. Returns the item, or None if nothing is selected. |
| `.clear()`           | Used to remove every item.                                                        |

Example:

```python
import easy_app

easy_app.load_app("To Do List")


def add_task():
    tasks.add(task_box.text)
    task_box.clear()


def finish_task():
    tasks.remove_selected()


task_box = easy_app.TextBox(placeholder = "New task")
easy_app.Button("Add", add_task)
tasks = easy_app.ListBox(["Homework", "Laundry"], width = 250, height = 200)
easy_app.Button("Finish", finish_task)

easy_app.end()
```

## Using the List

`items` is a list, so everything you know about lists works. The app updates right away.

```python
import easy_app

easy_app.load_app()

names = easy_app.ListBox(["Sam", "Alex"])

names.items.append("Jordan")
names.items.sort()
names.items[0] = "Alexis"

for name in names.items:
    print(name)

easy_app.end()
```
