# The App

## Loading the App

Every Easy App program must start with one of these. It opens your app in your web browser.

| Method                                                | Description                                                       |
| ----------------------------------------------------- | ----------------------------------------------------------------- |
| `EasyApp.loadApp()`                                   | Starts the app.                                                   |
| `EasyApp.loadApp(title)`                              | Also sets the name on the browser tab.                            |
| `EasyApp.loadApp(title, backgroundColor)`             | Also sets the color of the page.                                  |
| `EasyApp.loadApp(title, backgroundColor, port, openBrowser)` | Also sets the port (default 8800). Use `false` for `openBrowser` to open the page yourself. |

## Changing the Page

These work at any point in the program:

| Method                                                   | Default    | Description                                                       |
| -------------------------------------------------------- | ---------- | ----------------------------------------------------------------- |
| `EasyApp.setTitle(title)`                                | "Easy App" | The name on the browser tab.                                      |
| `EasyApp.setAppColor(color)` / `setAppColor(r, g, b)`    | "white"    | The color of the page.                                            |
| `EasyApp.setAppAlign(align)`                             | "center"   | Where widgets sit: "left", "center", "right", or "stretch".       |
| `EasyApp.setAppPadding(pixels)`                          | 20         | The space around the edge of the page. Use 0 to let a canvas touch the edges. |
| `EasyApp.setAppSpacing(pixels)`                          | 10         | The space between widgets.                                        |

```java
public class Main {
    public static void main(String[] args) {
        EasyApp.loadApp("Quiz Game", "light blue");
        EasyApp.setAppAlign("left");

        new EasyApp.Label("Welcome to the quiz!");

        EasyApp.end();
    }
}
```

## Ending the Program

`EasyApp.end()`

Every Easy App program must end with this method call. It keeps your program running so the browser can send it clicks and key presses, and it starts your [timers](timers-and-animation.md).

Closing the browser tab (or pressing Ctrl+C) stops your program. To print the finished page's HTML code, use `EasyApp.end(true)`.

## Closing the App with Code

`EasyApp.close()`

Used to stop the program from inside a handler.

```java
new EasyApp.Button("Quit", () -> {
    if (EasyApp.askYesNo("Are you sure you want to quit?")) {
        EasyApp.close();
    }
});
```

## When Something Goes Wrong

If Easy App finds a mistake, it throws an `EasyApp.EasyAppException` that says how to fix it.

If a handler has an error, Java prints it in the terminal and your app keeps running. **Check the terminal when a button seems to do nothing.**
