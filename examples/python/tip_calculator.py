# Tip Calculator
# Shows: text boxes, a dropdown, a button, a grid, and checking what was typed.

import easy_app

easy_app.load_app("Tip Calculator", "#f4f6f8")

easy_app.Label("Tip Calculator", size = 24, bold = True)


def calculate():
    try:
        bill = float(bill_box.text)
    except ValueError:
        easy_app.show_error("Please type a number for the bill.")
        return
    tip = bill * tip_menu.selected / 100
    result.text = f"Tip: ${tip:.2f}     Total: ${bill + tip:.2f}"


easy_app.Label("Bill:", row = 0, column = 0, align = "right")
bill_box = easy_app.TextBox(placeholder = "0.00", row = 0, column = 1)

easy_app.Label("Tip %:", row = 1, column = 0, align = "right")
tip_menu = easy_app.Dropdown([10, 15, 18, 20, 25], selected = 20, row = 1, column = 1, align = "stretch")

easy_app.Button("Calculate", calculate, row = 2, column = 0, column_span = 2, align = "stretch")
result = easy_app.Label("", size = 16)

# Pressing Enter does the same thing as the button.
easy_app.app_event_setup("<Return>", calculate)
bill_box.focus()

easy_app.end()
