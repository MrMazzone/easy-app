# Layout

You do not have to place every widget yourself. Make widgets in the order you want to see them.

## Stacking

Widgets stack from top to bottom.

```java
new EasyApp.Label("First");
new EasyApp.Label("Second");
new EasyApp.Label("Third");
```

## Rows and Columns

To put widgets side by side, use `setGrid(row, column)`. Rows and columns start counting at 0.

```java
new EasyApp.Label("Sign Up");

EasyApp.Label nameLabel = new EasyApp.Label("Name:");
nameLabel.setGrid(0, 0);
EasyApp.TextBox nameBox = new EasyApp.TextBox();
nameBox.setGrid(0, 1);

EasyApp.Label emailLabel = new EasyApp.Label("Email:");
emailLabel.setGrid(1, 0);
EasyApp.TextBox emailBox = new EasyApp.TextBox();
emailBox.setGrid(1, 1);

new EasyApp.Button("Sign Up");
```

Widgets in the grid share one grid. The grid sits in the stack where its first widget was made. In the example above, the title is above the grid and the button is below it.

If you want more than one grid, put each one in its own [Frame](frame.md).

## Loops Make Great Grids

```java
EasyApp.Label display = new EasyApp.Label("");

for (int i = 0; i < 9; i++) {
    int number = i + 1;
    EasyApp.Button button = new EasyApp.Button("" + number);
    button.setHandler(() -> display.setText(display.getText() + number));
    button.setGrid(i / 3, i % 3);
    button.setWidth(60);
}
```

## Layout Methods

Every widget has these methods:

| Method                                      | Default           | Description                                                              |
| ------------------------------------------- | ----------------- | ------------------------------------------------------------------------ |
| `setGrid(row, column)`                      | Not in the grid   | Puts the widget in a row and column, starting at 0.                      |
| `setGrid(row, column, rowSpan, columnSpan)` | Spans are 1       | Also sets how many rows and columns the widget covers.                   |
| `setAlign(align)`                           | The app's align   | "left", "center", or "right" in its space, or "stretch" to fill the space. |
| `setWidth(width)`                           | Just big enough   | The width of the widget in pixels.                                       |
| `setHeight(height)`                         | Just big enough   | The height of the widget in pixels.                                      |
| `setVisible(visible)`                       | true              | false = Widget cannot be seen and takes up no space.                     |

They have matching getters: `getRow()`, `getColumn()`, `getAlign()`, `getWidth()`, `getHeight()`, `isVisible()`, and `getFrame()`.

## Making Screens

To make an app with more than one screen, put each screen in a [Frame](frame.md). Show one frame and hide the others.

```java
EasyApp.Frame menu = new EasyApp.Frame();
EasyApp.Frame game = new EasyApp.Frame();
game.setVisible(false);

EasyApp.Button play = new EasyApp.Button("Play", () -> {
    menu.setVisible(false);
    game.setVisible(true);
});
menu.add(new EasyApp.Label("Main Menu"), play);

EasyApp.Button back = new EasyApp.Button("Back", () -> {
    game.setVisible(false);
    menu.setVisible(true);
});
game.add(new EasyApp.Label("The game goes here"), back);
```
