# ListBox

`new EasyApp.ListBox(item, item, ...)`

Shows a list of items. One item can be selected.

The list methods work like an `ArrayList`:

| Method                 | Description                                                                          |
| ---------------------- | ------------------------------------------------------------------------------------ |
| `add(item)`            | Used to add an item to the end of the list.                                          |
| `get(position)`        | Used to get the item at a position, starting at 0.                                   |
| `set(position, item)`  | Used to replace the item at a position.                                              |
| `remove(position)`     | Used to remove the item at a position. Returns the item.                             |
| `removeSelected()`     | Used to remove the selected item. Returns the item, or null if nothing is selected.  |
| `size()`               | Used to get how many items are in the list.                                          |
| `clear()`              | Used to remove every item.                                                           |
| `getItems()`           | Used to get a copy of the items as an `ArrayList<String>`.                           |
| `setItems(items)`      | Used to swap in a new list of items.                                                 |

And these work with the person using the app:

| Method                                  | Default | Description                                                |
| --------------------------------------- | ------- | ---------------------------------------------------------- |
| `setHandler(handler)`                   | None    | The code to run when an item is selected.                  |
| `setSelected(item)` / `getSelected()`   | null    | The item that is selected. null = Nothing is selected.     |
| `getSelectedIndex()`                    | -1      | The position of the selected item, starting at 0.          |
| `setEnabled(enabled)` / `isEnabled()`   | true    | false = Selection cannot be changed.                       |

It also has the [layout](layout.md) and [style](colors-and-style.md) methods.

Example:

```java
EasyApp.TextBox taskBox = new EasyApp.TextBox();
taskBox.setPlaceholder("New task");
EasyApp.Button addButton = new EasyApp.Button("Add");
EasyApp.ListBox tasks = new EasyApp.ListBox("Homework", "Laundry");
tasks.setWidth(250);
tasks.setHeight(200);

addButton.setHandler(() -> {
    tasks.add(taskBox.getText());
    taskBox.clear();
});
new EasyApp.Button("Finish", () -> tasks.removeSelected());

for (int i = 0; i < tasks.size(); i++) {
    System.out.println(tasks.get(i));
}
```
