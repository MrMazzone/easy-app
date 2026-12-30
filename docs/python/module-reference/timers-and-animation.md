# Timers and Animation

Timers run a function later, without stopping the rest of your app. Times are in milliseconds: 1000 milliseconds is 1 second.

Timers start when your program reaches `easy_app.end()`.

## Run a Function Over and Over

`every(milliseconds, handler)`

This is how you make animations and games.

```python
import easy_app

easy_app.load_app()

easy_app.Canvas(600, 300)
ball = easy_app.Circle((50, 150), 25, color = "red")
speed = 5


def move():
    global speed
    x = ball.center_xy[0] + speed
    if x < 25 or x > 575:
        speed = -speed
    ball.center_xy = (x, 150)


easy_app.every(16, move)

easy_app.end()
```

{% hint style="info" %}
`every(16, ...)` runs about 60 times a second, which looks smooth.
{% endhint %}

## Run a Function Once

`after(milliseconds, handler)`

```python
import easy_app

easy_app.load_app()

message = easy_app.Label("Get ready...", size = 30)


def go():
    message.text = "GO!"


easy_app.after(3000, go)

easy_app.end()
```

## Stopping a Timer

Both functions return a `Timer`. Keep it in a variable to stop it later.

| Name       | Description                                     |
| ---------- | ----------------------------------------------- |
| `.stop()`  | Used to stop the timer.                         |
| `.running` | True until the timer is stopped or is finished. |

```python
import easy_app

easy_app.load_app("Countdown")

seconds = 10


def tick():
    global seconds
    seconds = seconds - 1
    clock.text = str(seconds)
    if seconds == 0:
        timer.stop()
        easy_app.show_message("Time is up!")


clock = easy_app.Label("10", size = 60)
timer = easy_app.every(1000, tick)

easy_app.end()
```

## Holding Down a Key

For a game, let the keys change a speed and let the timer do the moving. The movement is smooth, and two keys can be held at once.

```python
import easy_app

easy_app.load_app()

canvas = easy_app.Canvas(500, 300, color = "black")
ship = easy_app.RegPolygon(3, (250, 250), 25, color = "white")
ship.rotate(-90)      # Point it up
speed = 0


def go_left():
    global speed
    speed = -6


def go_right():
    global speed
    speed = 6


def stop():
    global speed
    speed = 0


def move():
    ship.center_xy = (ship.center_xy[0] + speed, 250)


canvas.event_setup("<Left>", go_left)
canvas.event_setup("<Right>", go_right)
canvas.event_setup("<KeyRelease-Left>", stop)
canvas.event_setup("<KeyRelease-Right>", stop)
easy_app.every(16, move)

easy_app.end()
```

## If a Timer Has an Error

If a function run by `every()` has an error, Easy App prints the error in the terminal and stops that timer, so you do not get the same error 60 times a second.
