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
