# RadioButtons

`new EasyApp.RadioButtons(option, option, ...)`

A group of choices where only one can be picked. One `RadioButtons` object makes the whole group.

| Method                                | Default | Description                                                     |
| ------------------------------------- | ------- | --------------------------------------------------------------- |
| `setOptions(options)` / `getOptions()` |        | The choices. You can also use a `String[]`.                     |
| `setHandler(handler)`                 | None    | The code to run when a choice is picked.                        |
| `setSelected(option)` / `getSelected()` | null  | The choice that is picked. null = Nothing is picked.            |
| `getSelectedIndex()`                  | -1      | The position of the picked choice, starting at 0.               |
| `setEnabled(enabled)` / `isEnabled()` | true    | false = Choice cannot be changed.                               |

It also has the [layout](layout.md) and [style](colors-and-style.md) methods.

Example:

```java
new EasyApp.Label("What is the capital of Rhode Island?");
EasyApp.RadioButtons answers = new EasyApp.RadioButtons("Newport", "Providence", "Warwick");
EasyApp.Button button = new EasyApp.Button("Check");
EasyApp.Label result = new EasyApp.Label("");

button.setHandler(() -> {
    if ("Providence".equals(answers.getSelected())) {
        result.setText("Correct!");
    } else {
        result.setText("Try again.");
    }
});
```

{% hint style="info" %}
`getSelected()` is `null` until something is picked. Putting the text first, like `"Providence".equals(...)`, works even when it is `null`.
{% endhint %}
