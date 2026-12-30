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
