# Coming from Tkinter

If you know Tkinter, or have an older lesson that uses it, here is how things match up.

## The Same App, Both Ways

Tkinter:

```python
import tkinter as tk

root = tk.Tk()
root.title("Counter")

count = 0

def add_one():
    global count
    count = count + 1
    label.config(text = str(count))

label = tk.Label(root, text = "0", font = ("Arial", 24))
label.pack()
button = tk.Button(root, text = "Add 1", command = add_one)
button.pack()

root.mainloop()
```

Easy App:

```python
import easy_app

easy_app.load_app("Counter")

count = 0


def add_one():
    global count
    count = count + 1
    label.text = str(count)


label = easy_app.Label("0", size = 24)
easy_app.Button("Add 1", add_one)

easy_app.end()
```

## The Window

| Tkinter                          | Easy App                                      |
| -------------------------------- | --------------------------------------------- |
| `root = tk.Tk()`                 | `easy_app.load_app()`                         |
| `root.title("My App")`           | `easy_app.load_app("My App")` or `set_title()` |
| `root.config(bg = "blue")`       | `easy_app.set_app_color("blue")`              |
| `root.mainloop()`                | `easy_app.end()`                              |
| `root.destroy()`                 | `easy_app.close()`                            |
| `root.bind("<Return>", f)`       | `easy_app.app_event_setup("<Return>", f)`     |
| `root.after(1000, f)`            | `easy_app.after(1000, f)`                     |
| A function that calls `after()` on itself | `easy_app.every(1000, f)`            |

## Widgets

| Tkinter                          | Easy App                                                          |
| -------------------------------- | ----------------------------------------------------------------- |
| `Label`                          | [`Label`](module-reference/label.md)                              |
| `Button`                         | [`Button`](module-reference/button.md)                            |
| `Entry`                          | [`TextBox`](module-reference/textbox.md)                          |
| `Text`, `ScrolledText`           | [`TextArea`](module-reference/textarea.md)                        |
| `Checkbutton`                    | [`CheckBox`](module-reference/checkbox.md)                        |
| A group of `Radiobutton`s        | One [`RadioButtons`](module-reference/radiobuttons.md)            |
| `Combobox`, `OptionMenu`         | [`Dropdown`](module-reference/dropdown.md)                        |
| `Listbox`                        | [`ListBox`](module-reference/listbox.md)                          |
| `Scale`                          | [`Slider`](module-reference/slider.md)                            |
| `Frame`, `LabelFrame`            | [`Frame`](module-reference/frame.md)                              |
| `Canvas`                         | [`Canvas`](module-reference/canvas.md)                            |
| `Scrollbar`                      | Not needed. Long pages, lists, and text areas scroll on their own. |

## Using Widgets

| Tkinter                                     | Easy App                               |
| ------------------------------------------- | -------------------------------------- |
| `.pack()`                                   | Nothing! Widgets stack on their own.   |
| `.grid(row = 0, column = 1)`                | `row = 0, column = 1` when you make it |
| `columnspan = 2`                            | `column_span = 2`                      |
| `sticky = "w"`                              | `align = "left"`                       |
| `sticky = "ew"`                             | `align = "stretch"`                    |
| `.config(text = "Hi")`                      | `.text = "Hi"` or `.set_property(text = "Hi")` |
| `fg`, `bg`                                  | `text_color`, `background_color`       |
| `font = ("Arial", 16, "bold")`              | `font = "Arial", size = 16, bold = True` |
| `command = f`                               | `handler = f`                          |
| `.bind("<Enter>", f)`                       | `.event_setup("<Enter>", f)`           |
| `state = "disabled"`                        | `enabled = False`                      |
| `.pack_forget()`, `.grid_forget()`          | `.visible = False`                     |
| `.destroy()`                                | `.erase()`                             |
| `entry.get()`                               | `text_box.text`                        |
| `entry.delete(0, tk.END)`                   | `text_box.clear()`                     |
| `StringVar`, `IntVar`, `BooleanVar`         | Not needed. Use `.text`, `.value`, `.checked`, or `.selected`. |

## Dialogs

| Tkinter                          | Easy App                                       |
| -------------------------------- | ---------------------------------------------- |
| `messagebox.showinfo()`          | `easy_app.show_message()`                      |
| `messagebox.showwarning()`       | `easy_app.show_warning()`                      |
| `messagebox.showerror()`         | `easy_app.show_error()`                        |
| `messagebox.askyesno()`          | `easy_app.ask_yes_no()`                        |
| `messagebox.askokcancel()`       | `easy_app.ask_ok_cancel()`                     |
| `simpledialog.askstring()`       | `easy_app.ask_text()`                          |
| `simpledialog.askinteger()`      | `easy_app.ask_integer()`                       |
| `simpledialog.askfloat()`        | `easy_app.ask_float()`                         |
| `filedialog.askopenfile()`       | `easy_app.ask_file()`                          |
| `filedialog.asksaveasfile()`     | `easy_app.save_file()`                         |

{% hint style="info" %}
Tkinter dialogs put the title first. Easy App puts the message first, because the title is optional: `easy_app.show_message("You win!", "Game Over")`
{% endhint %}

## Canvas

| Tkinter                                  | Easy App                                            |
| ---------------------------------------- | --------------------------------------------------- |
| `canvas.create_rectangle(x1, y1, x2, y2)` | `easy_app.Rectangle((x, y), width, height)`        |
| `canvas.create_oval(x1, y1, x2, y2)`     | `easy_app.Circle(center, radius)` or `easy_app.Oval(center, width, height)` |
| `canvas.create_line(...)`                | `easy_app.Line((x1, y1), (x2, y2))`                 |
| `canvas.create_polygon(...)`             | `easy_app.Polygon([...])`                           |
| `canvas.create_text(x, y, text = "Hi")`  | `easy_app.Text((x, y), "Hi")`                       |
| `canvas.create_image(x, y, image = img)` | `easy_app.Image((x, y), img)`                       |
| `canvas.move(shape, 5, 0)`               | Change the shape's `xy` or `center_xy`              |
| `canvas.itemconfig(shape, fill = "red")` | `shape.color = "red"`                               |
| `canvas.delete(shape)`                   | `shape.erase()`                                     |
| `canvas.delete("all")`                   | `canvas.clear()`                                    |
| `PhotoImage(file = "cat.png")`           | `easy_app.open_image("cat.png")`                    |
