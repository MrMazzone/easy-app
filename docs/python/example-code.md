# Example Code

These programs are also in the [examples folder on GitHub](https://github.com/MrMazzone/easy-app/tree/main/examples).

## Example 1: Tip Calculator

A grid of labels and text boxes, a dropdown, and a button. It checks that the bill is really a number before it does the math.

```python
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
```

![The tip calculator](../images/tip-calculator.png)

## Example 2: Shopping List

A list box with buttons in a frame. It asks before clearing the list, and can open and save the list as a file.

```python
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
```

![The shopping list](../images/shopping-list.png)

## Example 3: Color Mixer

Three sliders change the shapes on a canvas.

```python
# Color Mixer
# Shows: sliders, and a canvas that changes with them.

import easy_app

easy_app.load_app("Color Mixer")

easy_app.Label("Color Mixer", size = 24, bold = True)

canvas = easy_app.Canvas(
    width = 400,
    height = 220,
    color = "black"
)

red_light = easy_app.Circle((70, 45), 25)
green_light = easy_app.Circle((70, 110), 25)
blue_light = easy_app.Circle((70, 175), 25)
mixed = easy_app.Circle((270, 110), 90)


def mix():
    red_light.color = (red.value, 0, 0)
    green_light.color = (0, green.value, 0)
    blue_light.color = (0, 0, blue.value)
    mixed.color = (red.value, green.value, blue.value)
    code.text = f"({red.value}, {green.value}, {blue.value})"


easy_app.Label("Red", row = 0, column = 0)
red = easy_app.Slider(0, 255, mix, value = 230, row = 0, column = 1)
easy_app.Label("Green", row = 1, column = 0)
green = easy_app.Slider(0, 255, mix, value = 120, row = 1, column = 1)
easy_app.Label("Blue", row = 2, column = 0)
blue = easy_app.Slider(0, 255, mix, value = 40, row = 2, column = 1)

code = easy_app.Label("", size = 16, bold = True)
mix()

easy_app.end()
```

![The color mixer](../images/color-mixer.png)

## Example 4: Paddle Ball

A full game. A timer moves the ball about 60 times a second, and the arrow keys move the paddle for as long as they are held down.

```python
# Paddle Ball
# Shows: a game with a timer, keys that can be held down, a score, and a restart button.

import random
import easy_app

easy_app.load_app("Paddle Ball", "midnight blue")

scoreboard = easy_app.Label("Score: 0", size = 20, bold = True)

canvas = easy_app.Canvas(
    width = 700,
    height = 450,
    color = "black"
)

paddle = easy_app.Rectangle(
    xy = (300, 420),
    width = 100,
    height = 14,
    color = "white"
)
ball = easy_app.Circle(
    center_xy = (350, 100),
    radius = 12,
    color = "orange"
)
message = easy_app.Text(
    center_xy = (350, 220),
    text = "Press Start, then use the arrow keys",
    color = "white",
    size = 18
)

playing = False
score = 0
paddle_speed = 0
ball_dx = 4
ball_dy = 4


def start():
    global playing, score, ball_dx, ball_dy
    playing = True
    score = 0
    ball_dx = random.choice([-4, 4])
    ball_dy = 4
    ball.center_xy = (random.randint(100, 600), 60)
    scoreboard.text = "Score: 0"
    message.visible = False
    start_button.enabled = False


def game_over():
    global playing
    playing = False
    message.text = "Game Over"
    message.visible = True
    start_button.enabled = True


def move_left(event):
    global paddle_speed
    paddle_speed = -9


def move_right(event):
    global paddle_speed
    paddle_speed = 9


def stop_paddle(event):
    global paddle_speed
    paddle_speed = 0


def play():
    """Moves everything a little bit. A timer runs this about 60 times a second."""
    global score, ball_dx, ball_dy
    if not playing:
        return

    # Move the paddle, but keep it on the canvas.
    paddle_x = max(0, min(600, paddle.xy[0] + paddle_speed))
    paddle.xy = (paddle_x, 420)

    # Move the ball and bounce it off the walls.
    x = ball.center_xy[0] + ball_dx
    y = ball.center_xy[1] + ball_dy
    if x < 12 or x > 688:
        ball_dx = -ball_dx
    if y < 12:
        ball_dy = -ball_dy

    # Did the paddle hit the ball?
    if ball_dy > 0 and 408 <= y <= 425 and paddle_x - 8 <= x <= paddle_x + 108:
        ball_dy = -ball_dy * 1.05
        score = score + 1
        scoreboard.text = "Score: " + str(score)

    ball.center_xy = (x, y)
    if y > 470:
        game_over()


start_button = easy_app.Button("Start", start)

canvas.event_setup("<Left>", move_left)
canvas.event_setup("<Right>", move_right)
canvas.event_setup("<KeyRelease-Left>", stop_paddle)
canvas.event_setup("<KeyRelease-Right>", stop_paddle)

easy_app.every(16, play)

easy_app.end()
```

![The paddle ball game](../images/paddle-ball.png)
