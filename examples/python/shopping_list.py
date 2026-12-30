# Shopping List
# Shows: a list box, a frame, dialogs, and opening and saving files.

import easy_app

easy_app.load_app("Shopping List", "honeydew")

easy_app.Label("Shopping List", size = 24, bold = True)


def show_count():
    count.text = f"{len(shopping.items)} things to buy"


def add_item():
    if item_box.text != "":
        shopping.add(item_box.text)
        item_box.clear()
        show_count()


def remove_item():
    if shopping.selected is None:
        easy_app.show_message("Click something in the list first.")
    else:
        shopping.remove_selected()
        show_count()


def clear_list():
    if easy_app.ask_yes_no("Remove everything from the list?"):
        shopping.clear()
        show_count()


def open_list():
    file = easy_app.ask_file("Choose a shopping list.", file_types = [".txt"])
    if file is not None:
        shopping.items = file.text.splitlines()
        show_count()


def save_list():
    easy_app.save_file("shopping_list.txt", "\n".join(shopping.items))


item_box = easy_app.TextBox(placeholder = "What do you need?", row = 0, column = 0)
easy_app.Button("Add", add_item, row = 0, column = 1)
item_box.event_setup("<Return>", add_item)

shopping = easy_app.ListBox(["Milk", "Eggs", "Bread"], width = 300)
count = easy_app.Label("3 things to buy")

buttons = easy_app.Frame()
easy_app.Button("Remove", remove_item, frame = buttons, column = 0, background_color = "red")
easy_app.Button("Clear", clear_list, frame = buttons, column = 1)
easy_app.Button("Open", open_list, frame = buttons, column = 2)
easy_app.Button("Save", save_list, frame = buttons, column = 3)

easy_app.end()
