# Dropdown

`new EasyApp.Dropdown(option, option, ...)`

A menu of choices where only one can be picked. It takes up less space than [RadioButtons](radiobuttons.md).

| Method                                      | Default     | Description                                              |
| ------------------------------------------- | ----------- | -------------------------------------------------------- |
| `setOptions(options)` / `getOptions()`      |             | The choices. You can also use a `String[]`.              |
| `setHandler(handler)`                       | None        | The code to run when a choice is picked.                 |
| `setSelected(option)` / `getSelected()`     | null        | The choice that is picked. null = Nothing is picked yet. |
| `getSelectedIndex()`                        | -1          | The position of the picked choice, starting at 0.        |
| `setPlaceholder(text)` / `getPlaceholder()` | "Choose..." | The words to show before a choice is picked.             |
| `setEnabled(enabled)` / `isEnabled()`       | true        | false = Choice cannot be changed.                        |

It also has the [layout](layout.md) and [style](colors-and-style.md) methods.

Example:

```java
EasyApp.Dropdown sizes = new EasyApp.Dropdown("12", "18", "24", "36");
sizes.setSelected("18");
EasyApp.Label message = new EasyApp.Label("Look at me!");
message.setSize(18);

sizes.setHandler(() -> message.setSize(Integer.parseInt(sizes.getSelected())));
```
