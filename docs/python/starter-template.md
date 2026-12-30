# Starter Template

To start making an app with Easy App, all you need is three lines of code. It is that easy!

```python
# Learn how to use Easy App!
# https://easy-app.joemazzone.net/

import easy_app                 # Import the module to use it

easy_app.load_app("My App")     # Always start your program with this

# --- Your main program below here ---



# --- Your main program ends here ---

easy_app.end()                  # Always end your program with this
```

When you run the program above, Easy App opens your app in your web browser at <http://localhost:8800/>. It is a blank page, ready for you to design.

{% hint style="info" %}
Close the browser tab (or press Ctrl+C) to stop your program. If you run your program again while the old tab is still open, the tab switches to the new version of your app.
{% endhint %}

## A First App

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

This app has three widgets: a text box, a button, and a label. When the button is clicked, Easy App runs the `say_hello` function. The function reads the text box and changes the label.

{% hint style="warning" %}
Give the button the **name** of your function with no parentheses: `say_hello`, not `say_hello()`.
{% endhint %}

## Your App is a Web Page

Easy App also writes your app to an `index.html` file in the same folder as your program. Open it any time to see how your app looked. The buttons only work while your program is running.
