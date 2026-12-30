# Starter Template

To start making an app with Easy App, all you need is two method calls inside `main`. It is that easy!

```java
// Learn how to use Easy App!
// https://easy-app.joemazzone.net/

public class Main {
    public static void main(String[] args) {
        EasyApp.loadApp("My App");    // Always start your program with this

        // --- Your main program below here ---



        // --- Your main program ends here ---

        EasyApp.end();                // Always end your program with this
    }
}
```

When you run the program above, Easy App opens your app in your web browser at <http://localhost:8800/>. It is a blank page, ready for you to design.

{% hint style="info" %}
Close the browser tab (or press Ctrl+C) to stop your program. If you run your program again while the old tab is still open, the tab switches to the new version of your app.
{% endhint %}

## A First App

```java
public class Main {
    public static void main(String[] args) {
        EasyApp.loadApp("My First App");

        EasyApp.TextBox nameBox = new EasyApp.TextBox();
        nameBox.setPlaceholder("What is your name?");

        EasyApp.Button button = new EasyApp.Button("Say Hello");
        EasyApp.Label greeting = new EasyApp.Label("");
        greeting.setSize(20);

        button.setHandler(() -> greeting.setText("Hello, " + nameBox.getText() + "!"));

        EasyApp.end();
    }
}
```

This app has three widgets: a text box, a button, and a label. When the button is clicked, Easy App runs the code after the arrow (`->`). It reads the text box and changes the label.

## Using Instance Variables

Code after an arrow cannot change a local variable. When your app needs to remember something, like a score, make a class with instance variables:

```java
public class Counter {
    private int count = 0;
    private EasyApp.Label label;

    public static void main(String[] args) {
        EasyApp.loadApp("Counter");
        new Counter();
        EasyApp.end();
    }

    public Counter() {
        label = new EasyApp.Label("0");
        label.setSize(30);
        new EasyApp.Button("Add 1", () -> addOne());
    }

    private void addOne() {
        count++;
        label.setText("" + count);
    }
}
```

## Your App is a Web Page

Easy App also writes your app to an `index.html` file in the folder you run your program from. Open it any time to see how your app looked. The buttons only work while your program is running.
