# Easy App - Python Module

Full Documentation - https://easy-app.joemazzone.net/

Easy App lets students build full apps and games with Python (or Java). It has buttons, text boxes, sliders, dialogs, and timers, plus a drawing canvas that works just like [Easy Draw](https://easy-draw.joemazzone.net/).

![A shopping list app made with Easy App](docs/images/shopping-list.png)

# Setup

It's easy!  Just download ```easy_app.py``` and include it in your project directory.

[Download!](https://github.com/MrMazzone/easy-app/releases/download/v1.0.0/easy_app.py)

Currently, the module is not on PyPI so it is not pip installable. Thus, you must download the ```easy_app.py``` file.

Easy App only uses the Python standard library, so there is nothing else to install.

# Your First App

```python
import easy_app

easy_app.load_app("My First App")

name_box = easy_app.TextBox(placeholder = "What is your name?")


def say_hello():
    greeting.text = "Hello, " + name_box.text + "!"


easy_app.Button("Say Hello", say_hello)
greeting = easy_app.Label("", size = 20)

easy_app.end()
```

More programs are in the [examples](examples) folder.

# Seeing Your App

When your program runs, Easy App:

1. Starts a small web server on your computer.
2. Opens your app in your web browser (http://localhost:8800/).

While your program is running, clicks, typing, and key presses in the browser are sent to your program. Easy App also writes the page to an ```index.html``` file in the same folder as your program, so you can look at it later. The page only works as an app while your program is running.

Close the browser tab (or press Ctrl+C) to stop your program.

Options for ```load_app()```:

- ```title``` - The name on the browser tab.
- ```background_color``` - The color of the page.
- ```align```, ```padding```, ```spacing``` - Where widgets sit on the page and how much space is around them.
- ```port``` - The port for your app. Default is ```8800```. Easy Draw uses a different port, so both can run at once.
- ```open_browser``` - Set to ```False``` if you want to open the page yourself.

# What's in It

- **Widgets:** ```Label```, ```Button```, ```TextBox```, ```TextArea```, ```CheckBox```, ```RadioButtons```, ```Dropdown```, ```ListBox```, ```Slider```, ```Frame```, ```Canvas```
- **Drawing:** the same shapes, text, images, and events as Easy Draw, on a canvas of any size
- **Layout:** widgets stack from top to bottom, or go in a grid with ```row``` and ```column```
- **Timers:** ```after()``` and ```every()```
- **Dialogs and files:** ```show_message()```, ```ask_yes_no()```, ```ask_text()```, ```ask_integer()```, ```ask_file()```, ```save_file()```, and more

The reference pages are in the [docs](docs/README.md) folder.

# Java Version

```EasyApp.java``` does the same thing for Java (Java 17 or newer). [Download it](https://github.com/MrMazzone/easy-app/releases/download/v1.0.0/EasyApp.java) and put it in the same folder as your program:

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

Compile and run it with ```javac *.java``` and ```java Main```.

How it differs from the Python version:

- Widgets and shapes are made with ```new EasyApp.Name(...)```. Optional properties use setters and getters, like ```setTextColor("red")``` and ```getText()```.
- ```setGrid(row, column)``` puts a widget in the grid, ```frame.add(widget)``` puts it in a frame, and ```canvas.add(shape)``` puts a shape on a different canvas.
- Handlers are lambdas: ```button.setHandler(() -> { ... })``` or ```shape.eventSetup("<Button-1>", event -> { ... })```.
- ```askInteger()```, ```askDouble()```, and ```askText()``` return ```null``` for Cancel.
- Mistakes throw an ```EasyApp.EasyAppException```.
- Files like images and ```index.html``` use the folder you run your program from.

# What is Easy App?

Easy App is the next step after Easy Draw. Easy Draw is for learning to code by drawing: it has one canvas with a grid and a color picker to help. Easy App takes away those limits so students can design a whole app.

The canvas code is the same in both: shapes, properties, and events all work the way they do in Easy Draw.

# Working on Easy App

The web page that shows the app is ```page/page.html```. Both ```easy_app.py``` and ```EasyApp.java``` have a copy of it inside. After you change it, run ```python3 page/sync_page.py``` to update both copies.

# Support

Easy App is free and open source. If it helps you or your students, you can [buy me a coffee](https://www.buymeacoffee.com/JoeMazzone) ☕

# About the Project
Easy App was created by [Joe Mazzone](https://www.linkedin.com/in/joe-mazzone/), professor at University of Rhode Island. Joe first built Easy App while working as Computer and Software Engineering instructor at William M. Davies, Jr. Career and Technical High School in Lincoln, Rhode Island.

Looking for a simple way to start drawing with code?  Check out the Easy Draw project: https://easy-draw.joemazzone.net/

For more information about Davies Career and Technical High School, visit https://www.daviestech.org/

For more information about Computer Science at University of Rhode Island, visit https://web.uri.edu/cs/
