#######################
# Hi students,
# DO NOT MESS AROUND WITH THIS FILE
# Please 😁
#######################

#######################
# Easy App Module
# Version 1.0.0
# Created by Joe Mazzone
# Documentation: https://easy-app.joemazzone.net/
#######################

#######################
# This module was developed for students to easily create full apps and
# games with Python.  It features widgets like buttons and text boxes, and a
# drawing canvas that works just like Easy Draw.
#
# Your app is a web page.  Easy App serves it from your computer while your
# program is running, so clicks, typing, and key presses reach your handlers.
#######################

# Easy App Docstring
"""
Easy App module - Objects and functions to easily create apps and games.
    Widgets:
        - Label
        - Button
        - TextBox
        - TextArea
        - CheckBox
        - RadioButtons
        - Dropdown
        - ListBox
        - Slider
        - Frame
        - Canvas
    Canvas drawing objects (the same as Easy Draw):
        - Rectangle
        - RegPolygon
        - Polygon
        - Line
        - Arc
        - Circle
        - Oval
        - Text
        - Image
    Functions:
        - load_app()
        - end()
        - close()
        - set_title()
        - set_app_color()
        - app_event_setup()
        - open_image()
        - rgb_convert()
    Timers:
        - after()
        - every()
    Dialogs and files:
        - show_message(), show_warning(), show_error()
        - ask_yes_no(), ask_ok_cancel(), ask_choice()
        - ask_text(), ask_integer(), ask_float()
        - ask_file(), save_file()
    Easy Draw functions, for the newest canvas:
        - set_canvas_color()
        - canvas_event_setup()
        - save_canvas()
"""

import atexit
import base64
import collections
import heapq
import inspect
import json
import math
import os
import queue
import re
import sys
import threading
import time
import traceback
import urllib.error
import urllib.parse
import urllib.request
import webbrowser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

VERSION = "1.0.0"
HTML_FILE = "index.html"


class EasyAppError(Exception):
    """Raised for error caused by not properly using Easy App."""
    def __init__(self, message="Seems you did something you shouldn't with Easy App..."):
        self.message = message
        super().__init__(self.message)


print("Welcome to Easy App! -- version " + VERSION + " -- https://easy-app.joemazzone.net/")

POINTS_LIST_ERROR = EasyAppError(
    message="The points_list must have an even number of values as it should contain xy coordinate pairs.")
LINE_COORDINATES_ERROR = EasyAppError(
    message="You must use xy1 and xy2 OR a points_list to create a line.")
LINE_STYLE_ERROR = EasyAppError(
    message="Line only supports \"round\" and \"cut\" as a style")

# --- Internal state ---
# Everything below is shared between your program and the little web server
# that talks to the browser, so it is guarded by _SCENE_LOCK.

_SCENE_LOCK = threading.RLock()
_STOP = threading.Event()
_LOADED = False
_RUN_ID = str(int(time.time() * 1000))
_APP = {}               # title, background, align, padding, spacing
_APP_EVENTS = []        # (event spec, handler)
_WIDGETS = {}           # ID -> widget, in the order they were made
_OBJECTS = {}           # ID -> widget or shape
_IMAGES = {}            # image ID -> data URI or link
_IMAGE_CACHE = {}       # absolute path or URL -> ImageFile
_CLIENTS = set()        # one queue per connected browser tab
_CONNECTED_BEFORE = False
_LAST_SEEN = 0
_WAITING = {}           # token -> message the browser still has to answer (dialogs and saves)
_ANSWERS = {}           # token -> queue for a dialog's answer
_DOWNLOADS = []         # files to save once a browser tab is open
_NEXT_ID = 0
_SERVER = None
_PORT = None
_OUT_DIR = os.getcwd()

# Handlers and timers take turns on one thread, like Tkinter.
_WAKE = threading.Condition()
_JOBS = collections.deque()     # (key, function) waiting to run
_TIMERS = []                    # heap of (time due, order, Timer)
_TIMERS_ON = False              # timers wait until your program reaches end()
_WORKER = None


# --- App functions ---

def load_app(title="Easy App", background_color="white", *, align="center", padding=20, spacing=10,
             port=8800, open_browser=True):
    """
    Starts Easy App.  Must be called before making any widgets.

    title - The name shown on the browser tab.
    background_color - The color of the page.
    align - Where widgets sit on the page: "left", "center", "right", or "stretch".
    padding - The space around the edge of the page in pixels.  Use 0 to let a canvas touch the edges.
    spacing - The space between widgets in pixels.
    port - The local web server port for your app.
    open_browser - Set to False if you want to open the page yourself.
    """
    global _LOADED, _OUT_DIR, _WORKER
    with _SCENE_LOCK:
        _LOADED = True
        _WIDGETS.clear()
        _OBJECTS.clear()
        _APP_EVENTS.clear()
        _APP.update({
            "title": str(title),
            "background": _check_color("white" if background_color is None else background_color, "background_color"),
            "align": _check_align(align),
            "padding": _check_size(padding, "padding"),
            "spacing": _check_size(spacing, "spacing"),
        })
        _OUT_DIR = _program_dir()
        _broadcast({"type": "scene", "scene": _snapshot()})
    _start_server(port)
    _write_html()
    if _WORKER is None:
        _WORKER = threading.Thread(target=_work, daemon=True)
        _WORKER.start()
    if _SERVER is not None:
        print("Your app is at " + _live_url())
        if open_browser:
            threading.Thread(target=_open_browser, daemon=True).start()


def set_title(title):
    """Used to change the name shown on the browser tab."""
    _change_app("title", str(title))


def set_app_color(color):
    """Used to set the background color of the whole page."""
    _change_app("background", _check_color(color, "color"))


def app_event_setup(event, handler):
    """Used to setup an event for the whole app, like a key press that works anywhere."""
    _require_app()
    spec = _parse_event(event)
    _check_handler(handler)
    with _SCENE_LOCK:
        _APP_EVENTS.append((spec, handler))
        _broadcast({"type": "app", "app": _app_dict()})


def end(print_html=False):
    """
    Every Easy App program must end with this function call.
    Keeps your program running so the browser can send it events, and starts your timers.
    Closing the browser tab (or pressing Ctrl+C) ends the program.
    Set print_html=True to print the finished page's HTML code.
    """
    global _TIMERS_ON
    _require_app()
    _write_html()
    if print_html:
        with _SCENE_LOCK:
            print(_build_html(live=False))
    with _WAKE:
        _TIMERS_ON = True
        _WAKE.notify_all()
    if _SERVER is None:
        return
    print("Close your Easy App browser tab or press Ctrl+C to stop your program.")
    try:
        while not _STOP.wait(0.2):
            if _tab_closed():
                break
        if _STOP.is_set():
            time.sleep(0.3)     # Let the browser show any last changes.
    except KeyboardInterrupt:
        pass


def close():
    """Used to stop the app from inside a handler, like for a Quit button."""
    _STOP.set()


def rgb_convert(rgb):
    """Used to convert an RGB color value to hex."""
    if len(rgb) != 3:
        raise EasyAppError(message="RGB colors must have 3 values.")
    for value in rgb:
        if not _is_number(value) or value < 0 or value > 255:
            raise EasyAppError(message="RGB values must be positive numbers and cannot exceed 255.")
    return "#%02x%02x%02x" % tuple(int(round(value)) for value in rgb)


# --- Timers ---

class Timer:
    """
    Runs a function later.  Made by after() and every().

    Methods
    -------
    .stop() - Used to cancel the timer.
    """
    _ORDER = 0

    def __init__(self, milliseconds, handler, args, repeat):
        _require_app()
        if not _is_number(milliseconds) or milliseconds < 0:
            raise EasyAppError("The time must be a number of milliseconds that is 0 or more, not " + repr(milliseconds) + ".")
        _check_handler(handler)
        self.running = True
        self._seconds = max(milliseconds / 1000, 0.001)
        self._handler = handler
        self._args = args
        self._repeat = repeat
        self._schedule(time.monotonic() + self._seconds)

    def stop(self):
        """Used to cancel the timer."""
        self.running = False

    def _schedule(self, due):
        self._due = due
        with _WAKE:
            Timer._ORDER += 1
            heapq.heappush(_TIMERS, (due, Timer._ORDER, self))
            _WAKE.notify_all()

    def _run(self):
        if not self.running:
            return
        if not self._repeat:
            self.running = False
        try:
            self._handler(*self._args)
        except Exception:
            if self._repeat:
                self.running = False
                print("Easy App stopped a repeating timer because of this error:", file=sys.stderr)
            raise
        if self.running:
            self._schedule(max(self._due + self._seconds, time.monotonic()))


def after(milliseconds, handler, *args):
    """
    Used to run a function once, after some time has passed.  1000 milliseconds is 1 second.
    Timers start when your program reaches easy_app.end().
    """
    return Timer(milliseconds, handler, args, False)


def every(milliseconds, handler, *args):
    """
    Used to run a function over and over, like for an animation.  1000 milliseconds is 1 second.
    Timers start when your program reaches easy_app.end().
    """
    return Timer(milliseconds, handler, args, True)


# --- Dialogs and files ---

def show_message(text, title=""):
    """Shows a message.  Your program waits until it is closed."""
    _ask("message", text, title, ["OK"])


def show_warning(text, title="Warning"):
    """Shows a warning message.  Your program waits until it is closed."""
    _ask("warning", text, title, ["OK"])


def show_error(text, title="Error"):
    """Shows an error message.  Your program waits until it is closed."""
    _ask("error", text, title, ["OK"])


def ask_yes_no(text, title=""):
    """Asks a question.  Returns True for Yes and False for No."""
    return _ask("ask", text, title, ["Yes", "No"])["button"] == "Yes"


def ask_ok_cancel(text, title=""):
    """Asks before doing something.  Returns True for OK and False for Cancel."""
    return _ask("ask", text, title, ["OK", "Cancel"])["button"] == "OK"


def ask_choice(text, choices, title=""):
    """
    Asks a question with your own buttons, like ask_choice("Save first?", ["Yes", "No", "Cancel"]).
    Returns the text of the button that was clicked, or None if the Escape key closed the dialog.
    """
    if isinstance(choices, str) or not isinstance(choices, (list, tuple)) or len(choices) == 0:
        raise EasyAppError("choices must be a list of button names, like [\"Yes\", \"No\", \"Cancel\"].")
    return _ask("ask", text, title, [str(choice) for choice in choices])["button"]


def ask_text(text, title="", *, value=""):
    """Asks for some text.  Returns a string, or None for Cancel.  value is what the box starts with."""
    answer = _ask("ask", text, title, ["OK", "Cancel"], input="text", value=str(value))
    return str(answer.get("value", "")) if answer["button"] == "OK" else None


def ask_integer(text, title="", *, value="", min=None, max=None):
    """Asks for a whole number.  Returns an int, or None for Cancel."""
    return _ask_number("integer", int, text, title, value, min, max)


def ask_float(text, title="", *, value="", min=None, max=None):
    """Asks for a number that can have a decimal.  Returns a float, or None for Cancel."""
    return _ask_number("float", float, text, title, value, min, max)


def ask_file(text="Choose a file.", title="", *, file_types=None):
    """
    Asks for a file to open.  Returns an OpenedFile, or None for Cancel.
    file_types can limit the choices, like ask_file(file_types=[".txt", ".csv"]).
    """
    accept = ",".join([file_types] if isinstance(file_types, str) else file_types or [])
    answer = _ask("ask", text, title, ["Open", "Cancel"], input="file", accept=accept)
    if answer["button"] != "Open":
        return None
    return OpenedFile(str(answer.get("name", "")), base64.b64decode(answer.get("data", "")))


def save_file(name, contents):
    """
    Saves text (or bytes) to a file in the browser's Downloads folder.
    To save next to your program instead, use Python's open() function.
    """
    _require_app()
    data = contents if isinstance(contents, bytes) else str(contents).encode("utf-8")
    message = {"type": "download", "name": str(name), "data": base64.b64encode(data).decode("ascii")}
    with _SCENE_LOCK:
        if _CLIENTS:
            next(iter(_CLIENTS)).put(message)
        else:
            _DOWNLOADS.append(message)


class OpenedFile:
    """
    A file chosen with ask_file().

    Properties
    ----------
    name - The file's name.
    text - The words in the file, as a string.
    data - Everything in the file, as bytes.  Used for files that are not text.
    """
    def __init__(self, name, data):
        self.name = name
        self.data = data

    @property
    def text(self):
        try:
            return self.data.decode("utf-8-sig").replace("\r\n", "\n")
        except UnicodeDecodeError:
            raise EasyAppError("\"" + self.name + "\" is not a text file.") from None


# --- Images ---

class ImageFile:
    """An image opened with open_image(). Give it to an Image, Label, or Button."""
    _TYPES = {
        ".png": "image/png", ".gif": "image/gif", ".jpg": "image/jpeg", ".jpeg": "image/jpeg",
        ".webp": "image/webp", ".bmp": "image/bmp", ".svg": "image/svg+xml",
    }
    _TYPES_ERROR = "Easy App can open .png, .gif, .jpg, .webp, .bmp, and .svg images, not \""
    _MAX_DOWNLOAD = 10 * 1024 * 1024

    def __init__(self, filename):
        self.ID = _new_id()
        if isinstance(filename, OpenedFile):
            self.filename = filename.name
            mime = self._TYPES.get(os.path.splitext(filename.name)[1].lower())
            if mime is None:
                raise EasyAppError(self._TYPES_ERROR + filename.name + "\".")
            self._src = "data:" + mime + ";base64," + base64.b64encode(filename.data).decode("ascii")
            return
        self.filename = filename
        if _is_url(filename):
            # The browser loads internet images itself, straight from the link.
            self._src = filename.strip()
            return
        path = _find_file(filename)
        mime = self._TYPES.get(os.path.splitext(path)[1].lower())
        if mime is None:
            raise EasyAppError(self._TYPES_ERROR + filename + "\".")
        with open(path, "rb") as file:
            self._src = "data:" + mime + ";base64," + base64.b64encode(file.read()).decode("ascii")

    @classmethod
    def _download(cls, url):
        """Downloads an internet image, for saving PNGs when the image's site blocks the browser."""
        request = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (Easy App " + VERSION + ")"})
        try:
            with urllib.request.urlopen(request, timeout=15) as response:
                content_type = response.headers.get_content_type()
                data = response.read(cls._MAX_DOWNLOAD + 1)
        except (urllib.error.URLError, OSError, ValueError) as error:
            reason = getattr(error, "reason", error)
            raise EasyAppError("Could not download the image at \"" + url + "\" (" + str(reason) + "). "
                                "Check that the link is correct and opens the image in your browser.") from None
        if len(data) > cls._MAX_DOWNLOAD:
            raise EasyAppError("The image at \"" + url + "\" is bigger than 10 MB. Try a smaller image.")
        if content_type in cls._TYPES.values():
            return data, content_type
        sniffed = _sniff_image_type(data)
        if sniffed is not None:
            return data, sniffed
        extension = os.path.splitext(urllib.parse.urlparse(url).path)[1].lower()
        if extension in cls._TYPES and not content_type.startswith("text/"):
            return data, cls._TYPES[extension]
        raise EasyAppError("The link \"" + url + "\" is not a .png, .gif, .jpg, .webp, .bmp, or .svg image. "
                            "Make sure you copy the image's address, not the web page's address.")


def open_image(filename):
    """
    Used to open an image file for Easy App to use.
    filename can be a file next to your program or a public image link that starts with http:// or https://.
    It can also be a file from ask_file().
    """
    if isinstance(filename, OpenedFile):
        key = filename
    elif _is_url(filename):
        key = filename.strip()
    else:
        key = os.path.abspath(_find_file(filename))
    _require_app()
    with _SCENE_LOCK:
        if key not in _IMAGE_CACHE:
            image = ImageFile(key if _is_url(filename) else filename)
            _IMAGE_CACHE[key] = image
            _IMAGES[image.ID] = image._src
            _broadcast({"type": "image", "id": image.ID, "src": image._src})
        return _IMAGE_CACHE[key]


class Event:
    """
    Information about an event. Easy App passes one to your event handler.

    Properties
    ----------
    x, y - The mouse position on the canvas or widget, in pixels.
    x_root, y_root - The mouse position on the screen, in pixels.
    char - The character typed (keyboard events only), as a string.
    keysym - The key symbol, like "a", "Up", or "space" (keyboard events only).
    keycode - The key code (keyboard events only).
    num - The mouse button number (mouse button events only).
    delta - How far the mouse wheel moved (mouse wheel events only).
    type - The event type, like "ButtonPress" or "KeyPress".
    widget - The widget or drawing object the event happened to. None for app events.
    """
    _TYPE_NAMES = {
        "down": "ButtonPress", "double": "ButtonPress", "triple": "ButtonPress", "up": "ButtonRelease",
        "move": "Motion", "keydown": "KeyPress", "keyup": "KeyRelease", "enter": "Enter", "leave": "Leave",
        "focusin": "FocusIn", "focusout": "FocusOut", "wheel": "MouseWheel",
        "click": "Click", "change": "Change",
    }

    def __init__(self, spec, data, widget=None):
        self.widget = widget
        self.type = self._TYPE_NAMES.get(spec["t"], "")
        self.x = int(data.get("x", 0))
        self.y = int(data.get("y", 0))
        self.x_root = int(data.get("x_root", 0))
        self.y_root = int(data.get("y_root", 0))
        self.char = str(data.get("char", ""))
        self.keysym = str(data.get("keysym", "??"))
        self.keycode = data.get("keycode", "??")
        self.num = data.get("num", "??")
        self.delta = int(data.get("delta", 0))

    def __repr__(self):
        return "<Event " + self.type + " x=" + str(self.x) + " y=" + str(self.y) + ">"


# --- Widgets ---

_NOT_GIVEN = object()
_LAYOUT = ("row", "column", "row_span", "column_span", "align", "visible")
_STYLE = ("width", "height", "text_color", "background_color", "font", "size", "bold", "italic", "underline",
          "border_color", "border_width")
_DEFAULTS = {
    "row": None, "column": None, "row_span": 1, "column_span": 1, "align": None, "visible": True, "enabled": True,
    "width": None, "height": None, "text_color": None, "background_color": None, "font": None, "size": None,
    "bold": False, "italic": False, "underline": False, "border_color": None, "border_width": 0,
}
_ALIGNS = ("left", "center", "right", "stretch")
_HINTS = {
    "color": "Use text_color or background_color.", "fg": "Use text_color.", "bg": "Use background_color.",
    "foreground": "Use text_color.", "background": "Use background_color.", "command": "Use handler.",
    "columnspan": "Use column_span.", "rowspan": "Use row_span.", "master": "Use frame.",
}


class Widget:
    """
    The parent class of every Easy App widget.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one or more of the property values of an instance.
    .erase() - Used to remove the instance from the app.
    .event_setup() - Used to bind an event and handler to the instance.
    .focus() - Used to put the keyboard in the widget.

    Properties for the layout of every widget
    -----------------------------------------
    frame - Default is None. The Frame to put the widget in. Can only be set when the widget is made.
    row, column - Default is None. Where the widget goes in the grid, starting at 0.
                  Without them, widgets stack from top to bottom.
    row_span, column_span - Default is 1. How many rows or columns the widget covers.
    align - Default is the app's or frame's align. "left", "center", "right", or "stretch" to fill the space.
    visible - Default is True. True = Widget can be seen. False = Widget cannot be seen.

    Properties for the look of every widget
    ---------------------------------------
    width, height - The size of the widget in pixels.
    text_color, background_color - RGB tuple, hexadecimal color value, or string containing color name.
    font, size, bold, italic, underline - The same as Easy Draw's Text.
    border_color, border_width - The border around the widget.

    Properties can be changed directly, like label.text = "Hello".
    """
    _PROPERTIES = _LAYOUT + _STYLE
    _EXTRA = ()             # settable names that are not in _PROPERTIES
    _VALUES = ()            # properties the person using the app can change too
    _KIND = ""

    def __init__(self, type_name, frame, options, **properties):
        _require_app()
        if frame is not None and (not isinstance(frame, Frame) or frame._erased):
            raise EasyAppError("frame must be a Frame that is in your app, like frame=my_frame.")
        for name, value in (("_ready", False), ("_erased", False), ("_events", []), ("_rev", 0),
                            ("ID", _new_id()), ("type", type_name), ("frame", frame)):
            object.__setattr__(self, name, value)
        for name in self._PROPERTIES:
            if name in _DEFAULTS:
                object.__setattr__(self, name, _DEFAULTS[name])
        for name in options:
            self._check_name(name)
        for name, value in properties.items():
            setattr(self, name, value)
        for name, value in options.items():
            setattr(self, name, value)
        self._find_cell()
        with _SCENE_LOCK:
            object.__setattr__(self, "_ready", True)
            _WIDGETS[self.ID] = self
            _OBJECTS[self.ID] = self
            self._redraw()

    def __setattr__(self, name, value):
        if name not in self._PROPERTIES:
            # Programs that build their own kind of widget can add any properties they want.
            if type(self).__module__ == __name__ and not name.startswith("_"):
                self._check_name(name)
            object.__setattr__(self, name, value)
            return
        with _SCENE_LOCK:
            object.__setattr__(self, name, self._clean(name, value))
            if name in self._VALUES:
                object.__setattr__(self, "_rev", self._rev + 1)
            if name in ("row", "column") and self._ready:
                self._find_cell()
            self._redraw()

    def to_string(self):
        """Used to print information about an instance."""
        return "Object: " + self.type + "\t ID: " + str(self.ID)

    def set_property(self, **properties):
        """Used to change one or more of the property values of an instance."""
        for name in properties:
            self._check_name(name)
        with _SCENE_LOCK:
            ready = self._ready
            object.__setattr__(self, "_ready", False)
            try:
                for name, value in properties.items():
                    setattr(self, name, value)
            finally:
                object.__setattr__(self, "_ready", ready)
            if "row" in properties or "column" in properties:
                self._find_cell()
            self._redraw()

    def erase(self):
        """Used to remove the instance from the app."""
        with _SCENE_LOCK:
            if self._erased:
                return
            object.__setattr__(self, "_erased", True)
            object.__setattr__(self, "_ready", False)
            _WIDGETS.pop(self.ID, None)
            _OBJECTS.pop(self.ID, None)
            _broadcast({"type": "remove", "id": self.ID})

    def event_setup(self, event, handler):
        """Used to bind an event and handler to the instance."""
        spec = _parse_event(event)
        _check_handler(handler)
        with _SCENE_LOCK:
            self._events.append((spec, handler))
            self._redraw()

    def focus(self):
        """Used to put the keyboard in the widget, so the person can start typing."""
        with _SCENE_LOCK:
            _APP["focus"] = self.ID
            _broadcast({"type": "focus", "id": self.ID})

    # Everything below is used internally by Easy App.

    def _check_name(self, name):
        settable = self._EXTRA + self._PROPERTIES
        if name in settable:
            return
        hint = _HINTS.get(name)
        if name == "frame":
            hint = "A widget's frame can only be picked when it is made."
        elif hint is not None and re.search(r"\w+(?=\W*$)", hint).group() not in settable + ("frame",):
            hint = None
        raise EasyAppError(self.type + " does not have a property called \"" + name + "\" that you can set. "
                           + (hint + " " if hint else "") + "Properties you can set: " + ", ".join(settable))

    def _find_cell(self):
        """Fills in the row or column when only one of them was given."""
        if self.row is None and self.column is None:
            return
        cells = [w for w in _WIDGETS.values() if w is not self and w.frame is self.frame and w.row is not None]
        row, column = self.row, self.column
        if row is None:
            # Like typing: stay on the last widget's row, unless that would go backwards.
            last = cells[-1] if cells else None
            row = 0 if last is None else last.row if column > last.column else last.row + last.row_span
        elif column is None:
            column = max([w.column + w.column_span for w in cells if w.row <= row < w.row + w.row_span], default=0)
        object.__setattr__(self, "row", row)
        object.__setattr__(self, "column", column)

    def _redraw(self):
        if self._ready and not self._erased:
            with _SCENE_LOCK:
                _broadcast({"type": "widget", "widget": self._to_dict()})

    def _to_dict(self):
        widget = {
            "id": self.ID, "kind": self._KIND, "parent": 0 if self.frame is None else self.frame.ID, "rev": self._rev,
            "row": self.row, "column": self.column, "rowSpan": self.row_span, "columnSpan": self.column_span,
            "align": self.align, "visible": self.visible, "enabled": getattr(self, "enabled", True),
            "width": self.width, "height": self.height,
            "style": self._look(),
            "events": [spec for spec, _ in self._events],
        }
        widget.update(self._details())
        return widget

    def _look(self):
        background = getattr(self, "background_color", None)
        text_color = getattr(self, "text_color", None)
        border_width = _border_width(self.border_color, self.border_width)
        return {
            "color": None if text_color is None else _css_color(text_color),
            "background": None if background is None else _css_color(background),
            "font": getattr(self, "font", None), "size": getattr(self, "size", None),
            "bold": getattr(self, "bold", False), "italic": getattr(self, "italic", False),
            "underline": getattr(self, "underline", False),
            "borderColor": _css_color(self.border_color), "borderWidth": border_width,
        }

    def _details(self):
        return {}

    def _use(self, value):
        """Stores what the person did in the browser.  Returns False if it does not make sense."""
        return False

    def _clean(self, name, value):
        """Checks and tidies a property value before it is stored."""
        if name in ("text_color", "background_color", "border_color"):
            return None if value is None else _check_color(value, name)
        if name in ("visible", "enabled", "bold", "italic", "underline", "password", "vertical", "show_value", "checked"):
            return bool(value)
        if name in ("row", "column"):
            if value is not None and (not isinstance(value, int) or isinstance(value, bool) or value < 0):
                raise EasyAppError(name + " must be a whole number that is 0 or more, not " + repr(value) + ".")
            return value
        if name in ("row_span", "column_span"):
            if not isinstance(value, int) or isinstance(value, bool) or value < 1:
                raise EasyAppError(name + " must be a whole number that is 1 or more, not " + repr(value) + ".")
            return value
        if name == "align":
            return None if value is None else _check_align(value)
        if name in ("width", "height", "size", "padding"):
            return None if value is None else _check_size(value, name)
        if name in ("border_width", "spacing"):
            return _check_size(value, name)
        if name in ("text", "placeholder"):
            return str(value)
        if name == "font":
            return None if value is None else str(value)
        if name == "handler":
            if value is None:
                return None
            _check_handler(value)
            return value
        if name == "image":
            if value is None or isinstance(value, ImageFile):
                return value
            if isinstance(value, (str, OpenedFile)):
                return open_image(value)
            raise EasyAppError("image must be made with easy_app.open_image(\"file_name.png\").")
        return value


class Label(Widget):
    """
    Shows text or a picture.

    Properties
    ----------
    text - Default is ""/empty string. The text to show. Use "\\n" for a new line.
    image - Default is None. A picture made with open_image(). Set width or height to resize it.

    Every widget also has the layout and look properties listed in help(easy_app.Widget).
    """
    _KIND = "label"
    _PROPERTIES = ("text", "image") + Widget._PROPERTIES

    def __init__(self, text="", *, image=None, frame=None, **options):
        super().__init__("Label", frame, options, text=text, image=image)

    def _details(self):
        return {"text": self.text, "image": None if self.image is None else self.image.ID}


class _Control(Widget):
    """The parent class of the widgets a person can use."""
    _PROPERTIES = ("handler", "enabled") + Widget._PROPERTIES

    def __init__(self, type_name, frame, options, handler, **properties):
        if handler is None:
            raise EasyAppError("The handler for a " + type_name + " was None. Use the function's name without "
                               "parentheses, like my_function and not my_function().")
        properties["handler"] = None if handler is _NOT_GIVEN else handler
        super().__init__(type_name, frame, options, **properties)


class Button(_Control):
    """
    A button to click.

    Properties
    ----------
    text - Default is ""/empty string. The text on the button.
    handler - The name of the function to run when the button is clicked.
    image - Default is None. A picture made with open_image(). Set width or height to resize it.
    enabled - Default is True. False = Button cannot be clicked.

    Every widget also has the layout and look properties listed in help(easy_app.Widget).
    """
    _KIND = "button"
    _PROPERTIES = ("text", "image") + _Control._PROPERTIES

    def __init__(self, text="", handler=_NOT_GIVEN, *, image=None, frame=None, **options):
        super().__init__("Button", frame, options, handler, text=text, image=image)

    def _details(self):
        return {"text": self.text, "image": None if self.image is None else self.image.ID}

    def _use(self, value):
        return True


class TextBox(_Control):
    """
    A box to type one line of text in.

    Properties
    ----------
    text - Default is ""/empty string. The text in the box. Use int() or float() to get a number from it.
    handler - The name of the function to run every time the text is changed by typing.
    placeholder - Default is ""/empty string. A gray hint that shows while the box is empty.
    password - Default is False. True = Hide what is typed.
    enabled - Default is True. False = Text cannot be typed.

    Methods
    -------
    .clear() - Used to empty the box.

    Every widget also has the layout and look properties listed in help(easy_app.Widget).
    """
    _KIND = "textbox"
    _PROPERTIES = ("text", "placeholder", "password") + _Control._PROPERTIES
    _VALUES = ("text",)

    def __init__(self, text="", handler=_NOT_GIVEN, *, placeholder="", password=False, frame=None, **options):
        super().__init__("TextBox", frame, options, handler, text=text, placeholder=placeholder, password=password)

    def clear(self):
        """Used to empty the box."""
        self.text = ""

    def _clean(self, name, value):
        if name == "text":
            return str(value).replace("\r", "").replace("\n", " ")
        return super()._clean(name, value)

    def _details(self):
        return {"value": self.text, "placeholder": self.placeholder, "password": self.password}

    def _use(self, value):
        object.__setattr__(self, "text", str(value))
        return True


class TextArea(_Control):
    """
    A box to type many lines of text in.

    Properties
    ----------
    text - Default is ""/empty string. The text in the box. Lines are separated by "\\n".
    handler - The name of the function to run every time the text is changed by typing.
    placeholder - Default is ""/empty string. A gray hint that shows while the box is empty.
    enabled - Default is True. False = Text cannot be typed.

    Methods
    -------
    .append(text) - Used to add text to the end, like for a log.
    .clear() - Used to empty the box.

    Every widget also has the layout and look properties listed in help(easy_app.Widget).
    """
    _KIND = "textarea"
    _PROPERTIES = ("text", "placeholder") + _Control._PROPERTIES
    _VALUES = ("text",)

    def __init__(self, text="", handler=_NOT_GIVEN, *, placeholder="", frame=None, **options):
        super().__init__("TextArea", frame, options, handler, text=text, placeholder=placeholder)

    def append(self, text):
        """Used to add text to the end. Start or end it with "\\n" for a new line."""
        with _SCENE_LOCK:
            self.text += str(text)

    def clear(self):
        """Used to empty the box."""
        self.text = ""

    def _clean(self, name, value):
        if name == "text":
            return str(value).replace("\r\n", "\n")
        return super()._clean(name, value)

    def _details(self):
        return {"value": self.text, "placeholder": self.placeholder}

    def _use(self, value):
        object.__setattr__(self, "text", str(value))
        return True


class CheckBox(_Control):
    """
    A box to check or uncheck.

    Properties
    ----------
    text - Default is ""/empty string. The words next to the box.
    handler - The name of the function to run when the box is checked or unchecked.
    checked - Default is False. True = Box is checked.
    enabled - Default is True. False = Box cannot be changed.

    Every widget also has the layout and look properties listed in help(easy_app.Widget).
    """
    _KIND = "checkbox"
    _PROPERTIES = ("text", "checked") + _Control._PROPERTIES
    _VALUES = ("checked",)

    def __init__(self, text="", handler=_NOT_GIVEN, *, checked=False, frame=None, **options):
        super().__init__("CheckBox", frame, options, handler, text=text, checked=checked)

    def _details(self):
        return {"text": self.text, "value": self.checked}

    def _use(self, value):
        object.__setattr__(self, "checked", bool(value))
        return True


class _ItemList(list):
    """A list that updates its widget whenever your program changes it."""
    def __init__(self, items, widget):
        super().__init__(items)
        self._widget = widget


def _watch(name):
    change = getattr(list, name)

    def changed(self, *args, **kwargs):
        with _SCENE_LOCK:
            result = change(self, *args, **kwargs)
            self._widget._list_changed()
        return result
    changed.__name__ = name
    changed.__doc__ = change.__doc__
    return changed


for _name in ("append", "extend", "insert", "remove", "pop", "clear", "sort", "reverse",
              "__setitem__", "__delitem__", "__iadd__", "__imul__"):
    setattr(_ItemList, _name, _watch(_name))


class _Choices(_Control):
    """The parent class of the widgets with a list to pick from."""
    _LIST = "options"
    _EXTRA = ("selected",)

    def __init__(self, type_name, frame, options, handler, items, selected, **properties):
        object.__setattr__(self, "_index", None)
        object.__setattr__(self, "_picked", None)
        object.__setattr__(self, "type", type_name)
        object.__setattr__(self, "_rev", 0)
        object.__setattr__(self, "_ready", False)
        setattr(self, self._LIST, items)
        self.selected = selected
        super().__init__(type_name, frame, options, handler, **properties)

    @property
    def selected(self):
        return self._picked

    @selected.setter
    def selected(self, value):
        items = getattr(self, self._LIST)
        if value is not None and value not in items:
            raise EasyAppError("\"" + str(value) + "\" is not one of the " + self._LIST + " in this " + self.type + ".")
        self._pick(None if value is None else items.index(value))

    @property
    def selected_index(self):
        """The position of the selected item, starting at 0.  None if nothing is selected."""
        return self._index

    def _pick(self, index):
        with _SCENE_LOCK:
            object.__setattr__(self, "_index", index)
            object.__setattr__(self, "_picked", None if index is None else getattr(self, self._LIST)[index])
            object.__setattr__(self, "_rev", self._rev + 1)
            self._redraw()

    def _list_changed(self):
        """Keeps the same item selected when the list around it changes."""
        items = getattr(self, self._LIST)
        index = self._index
        if index is not None and (index >= len(items) or items[index] != self._picked):
            index = items.index(self._picked) if self._picked in items else None
        self._pick(index)

    def __setattr__(self, name, value):
        super().__setattr__(name, value)
        if name == self._LIST:
            self._list_changed()

    def _clean(self, name, value):
        if name == self._LIST:
            if isinstance(value, str) or not hasattr(value, "__iter__"):
                raise EasyAppError(name + " must be a list, like [\"Red\", \"Green\", \"Blue\"].")
            return _ItemList(value, self)
        return super()._clean(name, value)

    def _details(self):
        return {"options": [str(item) for item in getattr(self, self._LIST)],
                "value": -1 if self._index is None else self._index}

    def _use(self, value):
        items = getattr(self, self._LIST)
        if not isinstance(value, int) or not 0 <= value < len(items):
            return False
        object.__setattr__(self, "_index", value)
        object.__setattr__(self, "_picked", items[value])
        return True


class RadioButtons(_Choices):
    """
    A group of buttons where only one can be picked.

    Properties
    ----------
    options - REQUIRED - A list of the choices.
    handler - The name of the function to run when a choice is picked.
    selected - Default is None. The choice that is picked.
    selected_index - The position of the picked choice in the list. Cannot be set.
    enabled - Default is True. False = Choice cannot be changed.

    Every widget also has the layout and look properties listed in help(easy_app.Widget).
    """
    _KIND = "radios"
    _PROPERTIES = ("options",) + _Control._PROPERTIES

    def __init__(self, options, handler=_NOT_GIVEN, *, selected=None, frame=None, **more):
        super().__init__("RadioButtons", frame, more, handler, options, selected)


class Dropdown(_Choices):
    """
    A menu that opens to show a list of choices.

    Properties
    ----------
    options - REQUIRED - A list of the choices.
    handler - The name of the function to run when a choice is picked.
    selected - Default is None. The choice that is picked.
    selected_index - The position of the picked choice in the list. Cannot be set.
    placeholder - Default is "Choose...". The words to show before a choice is picked.
    enabled - Default is True. False = Choice cannot be changed.

    Every widget also has the layout and look properties listed in help(easy_app.Widget).
    """
    _KIND = "dropdown"
    _PROPERTIES = ("options", "placeholder") + _Control._PROPERTIES
    _VALUES = ("placeholder",)

    def __init__(self, options, handler=_NOT_GIVEN, *, selected=None, placeholder="Choose...", frame=None, **more):
        super().__init__("Dropdown", frame, more, handler, options, selected, placeholder=placeholder)

    def _details(self):
        details = super()._details()
        details["placeholder"] = self.placeholder
        return details


class ListBox(_Choices):
    """
    A list that shows many items at once.  Clicking an item selects it.

    Properties
    ----------
    items - Default is an empty list. The items to show. Use it like any other list: my_list.items.append("Milk")
    handler - The name of the function to run when an item is selected.
    selected - Default is None. The item that is selected.
    selected_index - The position of the selected item in the list. Cannot be set.
    enabled - Default is True. False = Selection cannot be changed.

    Methods
    -------
    .add(item) - Used to add an item to the end of the list.
    .remove_selected() - Used to remove the selected item. Returns the item, or None if nothing is selected.
    .clear() - Used to remove every item.

    Every widget also has the layout and look properties listed in help(easy_app.Widget).
    """
    _KIND = "listbox"
    _LIST = "items"
    _PROPERTIES = ("items",) + _Control._PROPERTIES

    def __init__(self, items=(), handler=_NOT_GIVEN, *, selected=None, frame=None, **options):
        super().__init__("ListBox", frame, options, handler, items, selected)

    def add(self, item):
        """Used to add an item to the end of the list."""
        self.items.append(item)

    def remove_selected(self):
        """Used to remove the selected item. Returns the item, or None if nothing is selected."""
        with _SCENE_LOCK:
            index = self._index
            if index is None:
                return None
            self._pick(None)
            return self.items.pop(index)

    def clear(self):
        """Used to remove every item."""
        self.items.clear()


class Slider(_Control):
    """
    A handle to slide between two numbers.

    Properties
    ----------
    start - Default is 0. The smallest number.
    end - Default is 100. The biggest number.
    handler - The name of the function to run when the slider is moved.
    value - Default is start. The number the slider is on.
    step - Default is 1. How much the number changes at a time.
    vertical - Default is False. True = Slides up and down.
    show_value - Default is True. False = Hide the number next to the slider.
    enabled - Default is True. False = Slider cannot be moved.

    Every widget also has the layout and look properties listed in help(easy_app.Widget).
    """
    _KIND = "slider"
    _PROPERTIES = ("start", "end", "value", "step", "vertical", "show_value") + _Control._PROPERTIES
    _VALUES = ("start", "end", "value", "step")

    def __init__(self, start=0, end=100, handler=_NOT_GIVEN, *, value=None, step=1, vertical=False, show_value=True,
                 frame=None, **options):
        if _is_number(start) and _is_number(end) and start >= end:
            raise EasyAppError("A Slider's start must be smaller than its end.")
        super().__init__("Slider", frame, options, handler, start=start, end=end, step=step,
                         value=start if value is None else value, vertical=vertical, show_value=show_value)

    def __setattr__(self, name, value):
        super().__setattr__(name, value)
        if name in ("start", "end") and hasattr(self, "value"):
            self.value = self.value     # Keep the value between the new start and end.

    def _clean(self, name, value):
        if name in ("start", "end", "step"):
            _check_number(value, name)
            if name == "step" and value <= 0:
                raise EasyAppError("step must be more than 0.")
            return value
        if name == "value":
            return max(self.start, min(self.end, _check_number(value, name)))
        return super()._clean(name, value)

    def _details(self):
        return {"start": self.start, "end": self.end, "value": self.value, "step": self.step,
                "vertical": self.vertical, "showValue": self.show_value}

    def _use(self, value):
        if not _is_number(value):
            return False
        whole = all(isinstance(number, int) for number in (self.start, self.end, self.step))
        object.__setattr__(self, "value", int(value) if whole else float(value))
        return True


class Frame(Widget):
    """
    A box that holds other widgets.  Each frame has its own stack and grid.
    Put a widget in it with frame=, like easy_app.Label("Hi", frame=my_frame).
    Erasing or hiding a frame does the same to everything in it.

    Properties
    ----------
    padding - The space inside the frame's edge in pixels. Default is 10 with a border or background color, or else 0.
    spacing - Default is 10. The space between the widgets inside in pixels.

    Every widget also has the layout and look properties listed in help(easy_app.Widget).
    """
    _KIND = "frame"
    _PROPERTIES = ("padding", "spacing") + Widget._PROPERTIES

    def __init__(self, *, padding=None, spacing=10, frame=None, **options):
        super().__init__("Frame", frame, options, padding=padding, spacing=spacing)

    def erase(self):
        """Used to remove the frame and everything in it from the app."""
        with _SCENE_LOCK:
            for widget in list(_WIDGETS.values()):
                if widget.frame is self:
                    widget.erase()
            super().erase()

    def _details(self):
        padding = self.padding
        if padding is None:
            edge = self.background_color is not None or _border_width(self.border_color, self.border_width) > 0
            padding = 10 if edge else 0
        return {"padding": padding, "spacing": self.spacing}


class Canvas(Widget):
    """
    A place to draw, animate, and make games.  It works like Easy Draw's canvas, at any size.
    Drawing objects go on the newest canvas unless you pick one, like easy_app.Circle((50, 50), 20, canvas=my_canvas).

    Properties
    ----------
    width - Default is 600. The width of the canvas in pixels.
    height - Default is 600. The height of the canvas in pixels.
    color - Default is white. The background color of the canvas.
    border_color - Default is None. Color of the border.
    border_width - Default is 0px. Size of the border in pixels.

    Methods
    -------
    .event_setup() - Used to setup an event for the entire canvas and not just a drawing object.
    .clear() - Used to erase every drawing object on the canvas.
    .save() - Used to save the canvas as a PNG file next to your program.

    Every widget also has the layout properties listed in help(easy_app.Widget).
    """
    _KIND = "canvas"
    _PROPERTIES = ("width", "height", "color", "border_color", "border_width") + _LAYOUT

    def __init__(self, width=600, height=600, *, color="white", border_color=None, border_width=0, frame=None, **options):
        object.__setattr__(self, "_shapes", {})     # ID -> shape, in drawing order (bottom to top)
        super().__init__("Canvas", frame, options, width=width, height=height,
                         color="white" if color is None else color, border_color=border_color, border_width=border_width)

    def clear(self):
        """Used to erase every drawing object on the canvas."""
        with _SCENE_LOCK:
            for shape in list(self._shapes.values()):
                shape.erase()

    def erase(self):
        """Used to remove the canvas and its drawing from the app."""
        with _SCENE_LOCK:
            self.clear()
            super().erase()

    def save(self, name=None):
        """
        Saves the canvas as a PNG file next to your program.
        The picture is created by the browser, so the app must be open in a browser tab.
        """
        if name is None:
            name = ask_text("What would you like your picture's file name to be?")
        name = str(name or "").strip()
        if name.lower().endswith(".png"):
            name = name[:-4]
        if name == "":
            return
        with _SCENE_LOCK:
            token = _new_id()
            message = dict(self._to_dict(), type="save", token=token, name=name)
            message["shapes"] = [shape._to_dict() for shape in self._shapes.values()]
            _WAITING[token] = message
            _broadcast(message)
            if not _CLIENTS:
                print("Saving " + name + ".png once your app is open in the browser...")

    def _clean(self, name, value):
        if name in ("width", "height"):
            if not _is_number(value) or value <= 0:
                raise EasyAppError("A Canvas's " + name + " must be a number that is more than 0, not " + repr(value) + ".")
            return value
        if name == "color":
            return _check_color(value, name)
        return super()._clean(name, value)

    def _details(self):
        return {"color": _css_color(self.color)}


# --- Easy Draw functions ---
# These let Easy Draw programs work here.  They use the newest canvas.

def set_canvas_color(color):
    """Used to set the background color of the newest canvas."""
    _pick_canvas(None).color = color


def canvas_event_setup(event, handler):
    """Used to setup an event for the entire newest canvas and not just a drawing object."""
    _pick_canvas(None).event_setup(event, handler)


def save_canvas(name=None):
    """Saves the newest canvas as a PNG file next to your program."""
    _pick_canvas(None).save(name)


# --- Drawing Shapes ---
# These work the same as Easy Draw's.  They draw on the newest canvas unless you pick one with canvas=.

class Shape:
    """
    The parent class of every Easy App drawing object.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one of the property values of an instance.
    .rotate() - Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
    .erase() - Used to removed the instance from the canvas.
    .event_setup() - Used to bind an event and handler to the instance.

    Properties can also be changed directly, like shape.color = "red".
    """
    _PROPERTIES = ("visible", "angle")
    _STYLES = ()

    def __init__(self, type_name, canvas):
        canvas = _pick_canvas(canvas)
        object.__setattr__(self, "canvas", canvas)
        object.__setattr__(self, "_ready", False)
        object.__setattr__(self, "_erased", False)
        object.__setattr__(self, "_events", [])
        object.__setattr__(self, "_anchor_mode", "center")
        object.__setattr__(self, "_offset", (0, 0))
        object.__setattr__(self, "ID", _new_id())
        object.__setattr__(self, "type", type_name)
        self.angle = 0

    def __setattr__(self, name, value):
        if name in self._PROPERTIES:
            value = self._clean(name, value)
        object.__setattr__(self, name, value)
        if name in self._PROPERTIES:
            self._redraw()

    def to_string(self):
        """Used to print information about an instance."""
        return "Object: " + self.type + "\t ID: " + str(self.ID)

    def set_property(self, **properties):
        """Used to change one of the property values of an instance."""
        settable = self._settable()
        for name in properties:
            if name not in settable:
                raise EasyAppError(self.type + " does not have a property called \"" + name + "\". "
                                    + "Properties you can set: " + ", ".join(settable))
        ready = self._ready
        object.__setattr__(self, "_ready", False)
        try:
            for name, value in properties.items():
                setattr(self, name, value)
        finally:
            object.__setattr__(self, "_ready", ready)
        self._redraw()

    def rotate(self, angle):
        """Used to rotate the shape by x degrees. Negative values rotate the opposite direction."""
        self._rotate(angle, "center")

    def erase(self):
        """Used to removed the instance from the canvas."""
        with _SCENE_LOCK:
            if self._erased:
                return
            object.__setattr__(self, "_erased", True)
            object.__setattr__(self, "_ready", False)
            self.canvas._shapes.pop(self.ID, None)
            _OBJECTS.pop(self.ID, None)
            _broadcast({"type": "erase", "id": self.ID})

    def event_setup(self, event, handler):
        """Used to bind an event and handler to the instance."""
        spec = _parse_event(event)
        _check_handler(handler)
        self._events.append((spec, handler))
        self._redraw()

    # Everything below is used internally by Easy App.

    def _settable(self):
        return self._PROPERTIES

    def _show(self):
        """Adds the finished shape to the canvas."""
        with _SCENE_LOCK:
            object.__setattr__(self, "_ready", True)
            self.canvas._shapes[self.ID] = self
            _OBJECTS[self.ID] = self
            self._redraw()

    def _redraw(self):
        if self._ready and not self._erased:
            with _SCENE_LOCK:
                _broadcast({"type": "shape", "canvas": self.canvas.ID, "shape": self._to_dict()})

    def _center(self):
        raise NotImplementedError

    def _anchor(self, mode):
        return self._center()

    def _rotate(self, angle, mode):
        _check_number(angle, "angle")
        anchor = self._anchor(mode)
        # Keep the new anchor point where it is on screen, then turn around it.
        x, y = self._transform_point(anchor)
        object.__setattr__(self, "_offset", (x - anchor[0], y - anchor[1]))
        object.__setattr__(self, "_anchor_mode", mode)
        self.angle = self.angle + angle

    def _transform_point(self, point):
        """Where a point of the shape ends up after rotation."""
        ax, ay = self._anchor(self._anchor_mode)
        radians = math.radians(self.angle)
        dx = point[0] - ax
        dy = point[1] - ay
        return (dx * math.cos(radians) - dy * math.sin(radians) + ax + self._offset[0],
                dx * math.sin(radians) + dy * math.cos(radians) + ay + self._offset[1])

    def _to_dict(self):
        shape = self._geometry()
        shape.update({
            "id": self.ID,
            "visible": self.visible,
            "angle": _round(self.angle),
            "anchor": [_round(v) for v in self._anchor(self._anchor_mode)],
            "offset": [_round(v) for v in self._offset],
            "events": [spec for spec, _ in self._events],
        })
        return shape

    def _geometry(self):
        raise NotImplementedError

    def _paint(self):
        """Fill and border for shapes that have color, border_color, border_width, and dashes."""
        return {
            "fill": _css_color(self.color),
            "stroke": _css_color(self.border_color),
            "strokeWidth": _border_width(self.border_color, self.border_width),
            "dash": _dash_list(self.dashes),
        }

    def _clean(self, name, value):
        """Checks and tidies a property value before it is stored."""
        if name in ("color", "border_color"):
            if value is None and name == "border_color":
                return None
            return _check_color(value, name)
        if name == "dashes":
            if value is None:
                return None
            if _is_number(value):
                return (value, value)
            if isinstance(value, (tuple, list)) and all(_is_number(v) for v in value):
                return tuple(value)
            raise EasyAppError("dashes must be a number, like dashes = 25.")
        if name in ("xy", "center_xy"):
            return _check_point(value, name)
        if name == "points_list":
            return _check_points(value)
        if name == "nsides":
            if not isinstance(value, int) or isinstance(value, bool) or value < 3:
                raise EasyAppError("nsides must be a whole number that is 3 or more.")
            return value
        if name == "style":
            style = str(value).lower()
            if style not in self._STYLES:
                if self._STYLES == ("round", "cut"):
                    raise LINE_STYLE_ERROR
                raise EasyAppError(self.type + " only supports these styles: " + ", ".join(self._STYLES))
            return style
        if name in ("visible", "bold", "italic", "underline", "strikethrough", "arrow_start", "arrow_end"):
            return bool(value)
        if name in ("text", "font"):
            return str(value)
        if name == "image":
            if isinstance(value, ImageFile):
                return value
            if isinstance(value, str):
                return open_image(value)
            raise EasyAppError("image must be made with easy_app.open_image(\"file_name.png\").")
        _check_number(value, name)
        return value


class Rectangle(Shape):
    """
    Draws a rectangle from the top-left corner (x, y) with a given width and height.

    Properties
    ----------
    xy - REQUIRED - The x and y coordinate of the rectangle's top-left corner as a tuple.
    width - REQUIRED - The width of the rectangle in pixels.
    height - REQUIRED - The height of the rectangle in pixels.
    color - Default is black. RGB tuple color value, hexadecimal color value, or string containing color name can be used.
    border_color - Default is None. Color of the border.
    border_width - Default is 0px. Size of the border in pixels.
    dashes - Default is None. Size of the dashes for the border in pixels.
    visible - Default is True. True = Shape can be seen. False = Shape cannot be seen.
    canvas - Default is the newest canvas. The Canvas to draw on, for apps with more than one.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one of the property values of an instance.
    .rotate() - Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
                Use .rotate(45, from_top_left=True) to turn it around its top-left corner instead of its center.
    .erase() - Used to removed the instance from the canvas.
    .event_setup() - Used to bind an event and handler to the instance.
    """
    _PROPERTIES = ("xy", "width", "height", "color", "border_color", "border_width", "dashes", "visible", "angle")

    def __init__(self, xy, width, height, *, color="black", border_color=None, border_width=0, dashes=None, visible=True, canvas=None):
        super().__init__("Rectangle", canvas)
        self.xy = xy
        self.width = width
        self.height = height
        self.color = color
        self.border_color = border_color
        self.border_width = border_width
        self.dashes = dashes
        self.visible = visible
        self._show()

    def rotate(self, angle, from_top_left=False):
        """
        Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
        Set from_top_left=True to rotate around the top-left corner instead of the center.
        """
        self._rotate(angle, "top_left" if from_top_left else "center")

    def _anchor(self, mode):
        if mode == "top_left":
            return self.xy
        return self._center()

    def _center(self):
        return (self.xy[0] + self.width / 2, self.xy[1] + self.height / 2)

    def _geometry(self):
        x, y = self.xy
        shape = {"kind": "polygon", "points": _round_list([x, y, x + self.width, y,
                                                           x + self.width, y + self.height, x, y + self.height])}
        shape.update(self._paint())
        return shape


class RegPolygon(Shape):
    """
    Draws a regular polygon, n sided shape with equal sides.

    Properties
    ----------
    nsides - REQUIRED - The number of sides the polygon has.
    center_xy - REQUIRED - The x and y coordinate of the polygon's center as a tuple.
    radius - REQUIRED - The distance in pixels from the center to any outer point.
    color - Default is black. RGB tuple color value, hexadecimal color value, or string containing color name can be used.
    border_color - Default is None. Color of the border.
    border_width - Default is 0px. Size of the border in pixels.
    dashes - Default is None. Size of the dashes for the border in pixels.
    visible - Default is True. True = Shape can be seen. False = Shape cannot be seen.
    canvas - Default is the newest canvas. The Canvas to draw on, for apps with more than one.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one of the property values of an instance.
    .rotate() - Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
    .erase() - Used to removed the instance from the canvas.
    .event_setup() - Used to bind an event and handler to the instance.
    """
    _PROPERTIES = ("nsides", "center_xy", "radius", "color", "border_color", "border_width", "dashes", "visible", "angle")

    def __init__(self, nsides, center_xy, radius, *, color="black", border_color=None, border_width=0, dashes=None, visible=True, canvas=None):
        super().__init__("Regular Polygon", canvas)
        self.nsides = nsides
        self.center_xy = center_xy
        self.radius = radius
        self.color = color
        self.border_color = border_color
        self.border_width = border_width
        self.dashes = dashes
        self.visible = visible
        self._show()

    def __setattr__(self, name, value):
        super().__setattr__(name, value)
        if name == "nsides":
            object.__setattr__(self, "type", str(self.nsides) + "-Sided Regular Polygon")

    def _center(self):
        return self.center_xy

    def _geometry(self):
        points = []
        for i in range(self.nsides):
            angle = 2 * math.pi * i / self.nsides
            points.append(self.center_xy[0] + self.radius * math.cos(angle))
            points.append(self.center_xy[1] + self.radius * math.sin(angle))
        shape = {"kind": "polygon", "points": _round_list(points)}
        shape.update(self._paint())
        return shape


class Polygon(Shape):
    """
    Draws a polygon using a list of points.

    Properties
    ----------
    points_list - REQUIRED - A list of x y coordinates identifying the points of the polygon. List must have an even number of values.
    color - Default is black. RGB tuple color value, hexadecimal color value, or string containing color name can be used.
    border_color - Default is None. Color of the border.
    border_width - Default is 0px. Size of the border in pixels.
    dashes - Default is None. Size of the dashes for the border in pixels.
    visible - Default is True. True = Shape can be seen. False = Shape cannot be seen.
    canvas - Default is the newest canvas. The Canvas to draw on, for apps with more than one.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one of the property values of an instance.
    .rotate() - Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
    .erase() - Used to removed the instance from the canvas.
    .event_setup() - Used to bind an event and handler to the instance.
    """
    _PROPERTIES = ("points_list", "color", "border_color", "border_width", "dashes", "visible", "angle")

    def __init__(self, points_list, *, color="black", border_color=None, border_width=0, dashes=None, visible=True, canvas=None):
        super().__init__("Polygon", canvas)
        self.points_list = points_list
        self.color = color
        self.border_color = border_color
        self.border_width = border_width
        self.dashes = dashes
        self.visible = visible
        self._show()

    def __setattr__(self, name, value):
        super().__setattr__(name, value)
        if name == "points_list":
            object.__setattr__(self, "nsides", len(self.points_list) // 2)
            object.__setattr__(self, "type", str(self.nsides) + "-Sided Polygon")

    def _center(self):
        return _average_point(self.points_list)

    def _geometry(self):
        shape = {"kind": "polygon", "points": _round_list(self.points_list)}
        shape.update(self._paint())
        return shape


class Line(Shape):
    """
    Draws a line using a starting xy coordinate and ending xy coordinate.

    Properties
    ----------
    xy1 - REQUIRED - The starting xy coordinate of the line as a tuple.
    xy2 - REQUIRED - The ending xy coordinate of the line as a tuple.
    points_list - Use instead of xy1 and xy2 to draw a line through many points.
    color - Default is black. RGB tuple color value, hexadecimal color value, or string containing color name can be used.
    thickness - Default is 5px. The width of the line.
    dashes - Default is None. Size of the dashes for the border in pixels.
    arrow_start - Default is False. Add an arrow to the start of the line.
    arrow_end - Default is False. Add an arrow to the end of the line.
    style - Default is "round". Use "cut" for square line ends.
    visible - Default is True. True = Shape can be seen. False = Shape cannot be seen.
    canvas - Default is the newest canvas. The Canvas to draw on, for apps with more than one.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one of the property values of an instance.
    .rotate() - Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
    .erase() - Used to removed the instance from the canvas.
    .event_setup() - Used to bind an event and handler to the instance.
    """
    _PROPERTIES = ("points_list", "color", "thickness", "dashes", "arrow_start", "arrow_end", "style", "visible", "angle")
    _STYLES = ("round", "cut")

    def __init__(self, xy1=None, xy2=None, *, points_list=None, color="black", thickness=5,
                 dashes=None, arrow_start=False, arrow_end=False, style="round", visible=True, canvas=None):
        super().__init__("Line", canvas)
        if points_list is None:
            if xy1 is None or xy2 is None:
                raise LINE_COORDINATES_ERROR
            points_list = list(_check_point(xy1, "xy1")) + list(_check_point(xy2, "xy2"))
        self.points_list = points_list
        self.color = color
        self.thickness = thickness
        self.dashes = dashes
        self.arrow_start = arrow_start
        self.arrow_end = arrow_end
        self.style = style
        self.visible = visible
        self._show()

    @property
    def xy1(self):
        return tuple(self.points_list[0:2])

    @xy1.setter
    def xy1(self, value):
        self.points_list = list(_check_point(value, "xy1")) + self.points_list[2:]

    @property
    def xy2(self):
        return tuple(self.points_list[-2:])

    @xy2.setter
    def xy2(self, value):
        self.points_list = self.points_list[:-2] + list(_check_point(value, "xy2"))

    def _settable(self):
        return ("xy1", "xy2") + self._PROPERTIES

    def _center(self):
        return _average_point(self.points_list)

    def _geometry(self):
        return {
            "kind": "line",
            "points": _round_list(self.points_list),
            "color": _css_color(self.color),
            "width": self.thickness,
            "dash": _dash_list(self.dashes),
            "arrowStart": self.arrow_start,
            "arrowEnd": self.arrow_end,
            "style": self.style,
        }


class Circle(Shape):
    """
    Draws a circle with a center coordinate and a radius.

    Properties
    ----------
    center_xy - REQUIRED - The center coordinate (x, y) of the circle.
    radius - REQUIRED - The measurement in pixels from the center of the circle to the edge.
    color - Default is black. RGB tuple color value, hexadecimal color value, or string containing color name can be used.
    border_color - Default is None. Color of the border.
    border_width - Default is 0px. Size of the border in pixels.
    dashes - Default is None. Size of the dashes for the border in pixels.
    visible - Default is True. True = Shape can be seen. False = Shape cannot be seen.
    canvas - Default is the newest canvas. The Canvas to draw on, for apps with more than one.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one of the property values of an instance.
    .rotate() - Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
    .erase() - Used to removed the instance from the canvas.
    .event_setup() - Used to bind an event and handler to the instance.
    """
    _PROPERTIES = ("center_xy", "radius", "color", "border_color", "border_width", "dashes", "visible", "angle")

    def __init__(self, center_xy, radius, *, color="black", border_color=None, border_width=0, dashes=None, visible=True, canvas=None):
        super().__init__("Circle", canvas)
        self.center_xy = center_xy
        self.radius = radius
        self.color = color
        self.border_color = border_color
        self.border_width = border_width
        self.dashes = dashes
        self.visible = visible
        self._show()

    def _center(self):
        return self.center_xy

    def _geometry(self):
        shape = {"kind": "ellipse", "cx": _round(self.center_xy[0]), "cy": _round(self.center_xy[1]),
                 "rx": _round(self.radius), "ry": _round(self.radius)}
        shape.update(self._paint())
        return shape


class Oval(Shape):
    """
    Draws an oval with a center coordinate, a width, and a height.

    Properties
    ----------
    center_xy - REQUIRED - The center coordinate (x, y) of the oval.
    width - REQUIRED - The measurement in pixels of the left edge to the right edge of the oval.
    height - REQUIRED - The measurement in pixels of the top edge to the bottom edge of the oval.
    color - Default is black. RGB tuple color value, hexadecimal color value, or string containing color name can be used.
    border_color - Default is None. Color of the border.
    border_width - Default is 0px. Size of the border in pixels.
    dashes - Default is None. Size of the dashes for the border in pixels.
    visible - Default is True. True = Shape can be seen. False = Shape cannot be seen.
    canvas - Default is the newest canvas. The Canvas to draw on, for apps with more than one.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one of the property values of an instance.
    .rotate() - Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
    .erase() - Used to removed the instance from the canvas.
    .event_setup() - Used to bind an event and handler to the instance.
    """
    _PROPERTIES = ("center_xy", "width", "height", "color", "border_color", "border_width", "dashes", "visible", "angle")

    def __init__(self, center_xy, width, height, *, color="black", border_color=None, border_width=0, dashes=None, visible=True, canvas=None):
        super().__init__("Oval", canvas)
        self.center_xy = center_xy
        self.width = width
        self.height = height
        self.color = color
        self.border_color = border_color
        self.border_width = border_width
        self.dashes = dashes
        self.visible = visible
        self._show()

    def _center(self):
        return self.center_xy

    def _geometry(self):
        shape = {"kind": "ellipse", "cx": _round(self.center_xy[0]), "cy": _round(self.center_xy[1]),
                 "rx": _round(self.width / 2), "ry": _round(self.height / 2)}
        shape.update(self._paint())
        return shape


class Arc(Shape):
    """
    Draws a arc using a slice of a circle.

    Properties
    ----------
    center_xy - REQUIRED - The center coordinate (x, y) of the circle used to create the arc.
    width - REQUIRED - The width of the circle used to create the arc.
    height - REQUIRED - The height of the circle used to create the arc.
    sweep_angle - REQUIRED - The amount of the arc to show. From 0 to the angle in degrees identified.
    color - Default is black. RGB tuple color value, hexadecimal color value, or string containing color name can be used.
    border_color - Default is None. Color of the border.
    border_width - Default is 0px. Size of the border in pixels.
    dashes - Default is None. Size of the dashes for the border in pixels.
    style - Default is "pieslice". The arc comes in three styles choices: "pieslice", "chord", and "arc"
    visible - Default is True. True = Shape can be seen. False = Shape cannot be seen.
    canvas - Default is the newest canvas. The Canvas to draw on, for apps with more than one.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one of the property values of an instance.
    .rotate() - Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
    .erase() - Used to removed the instance from the canvas.
    .event_setup() - Used to bind an event and handler to the instance.
    """
    _PROPERTIES = ("center_xy", "width", "height", "sweep_angle", "color", "border_color", "border_width",
                   "dashes", "style", "visible", "angle")
    _STYLES = ("pieslice", "chord", "arc")

    def __init__(self, center_xy, width, height, sweep_angle, *,
                 color="black", border_color=None, border_width=0, dashes=None, style="pieslice", visible=True, canvas=None):
        super().__init__("Arc", canvas)
        self.center_xy = center_xy
        self.width = width
        self.height = height
        self.sweep_angle = sweep_angle
        self.color = color
        self.border_color = border_color
        self.border_width = border_width
        self.dashes = dashes
        self.style = style
        self.visible = visible
        self._show()

    def _center(self):
        return self.center_xy

    def _geometry(self):
        # Without a border_color, the arc's outline uses its color (the "arc" style is only an outline).
        stroke_color = self.color if self.border_color is None else self.border_color
        if self.style == "arc":
            fill = "none"
            stroke_width = max(self.border_width, 1)
        else:
            fill = _css_color(self.color)
            stroke_width = _border_width(self.border_color, self.border_width)
        return {
            "kind": "arc", "style": self.style,
            "cx": _round(self.center_xy[0]), "cy": _round(self.center_xy[1]),
            "rx": _round(self.width / 2), "ry": _round(self.height / 2),
            "start": 0, "extent": _round(self.sweep_angle),
            "fill": fill, "stroke": _css_color(stroke_color), "strokeWidth": stroke_width,
            "dash": _dash_list(self.dashes),
        }


# --- Text and Images ---

class Text(Shape):
    """
    Draws text from a center coordinate.

    Properties
    ----------
    center_xy - REQUIRED - The center coordinate (x, y) of where to draw the text.
    text - Default is ""/empty string. The text you want to display.
    color - Default is black. RGB tuple color value, hexadecimal color value, or string containing color name can be used.
    font - Default is Arial. The font family used for the text. Font must be installed on machine to be used.
    size - Default is 16. The font size of the text.
    bold - Default is False. When set to True, it bolds the text.
    italic - Default is False. When set to True, it italicizes the text.
    underline - Default is False. When set to True, it underlines the text.
    strikethrough - Default is False. When set to True, it strikes-out the text.
    visible - Default is True. True = Text can be seen. False = Text cannot be seen.
    canvas - Default is the newest canvas. The Canvas to draw on, for apps with more than one.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one of the property values of an instance.
    .rotate() - Used to rotate the shape by x degrees. Negative values rotate the opposite direction.
    .erase() - Used to removed the instance from the canvas.
    .event_setup() - Used to bind an event and handler to the instance.
    """
    _PROPERTIES = ("center_xy", "text", "color", "font", "size", "bold", "italic", "underline",
                   "strikethrough", "visible", "angle")

    def __init__(self, center_xy, text="", *, color="black", font="Arial", size=16,
                 bold=False, italic=False, underline=False, strikethrough=False, visible=True, canvas=None):
        super().__init__("Text", canvas)
        self.center_xy = center_xy
        self.text = text
        self.color = color
        self.font = font
        self.size = size
        self.bold = bold
        self.italic = italic
        self.underline = underline
        self.strikethrough = strikethrough
        self.visible = visible
        self._show()

    def _center(self):
        return self.center_xy

    def _geometry(self):
        return {
            "kind": "text", "x": _round(self.center_xy[0]), "y": _round(self.center_xy[1]),
            "text": self.text, "color": _css_color(self.color), "font": self.font, "size": self.size,
            "bold": self.bold, "italic": self.italic, "underline": self.underline, "strike": self.strikethrough,
        }


class Image(Shape):
    """
    Draws an image from an image file.

    Properties
    ----------
    center_xy - REQUIRED - The center coordinate (x, y) of where to draw the image.
    image - REQUIRED - The image file to draw. Use the open_image() function to create the image object.
    visible - Default is True. True = Image can be seen. False = Image cannot be seen.
    canvas - Default is the newest canvas. The Canvas to draw on, for apps with more than one.

    Methods
    -------
    .to_string() - Used to print information about an instance.
    .set_property() - Used to change one of the property values of an instance.
    .rotate() - Used to rotate the image by x degrees. Negative values rotate the opposite direction.
    .erase() - Used to removed the instance from the canvas.
    .event_setup() - Used to bind an event and handler to the instance.
    """
    _PROPERTIES = ("center_xy", "image", "visible", "angle")

    def __init__(self, center_xy, image, *, visible=True, canvas=None):
        super().__init__("Image", canvas)
        self.center_xy = center_xy
        self.image = image
        self.visible = visible
        self._show()

    def _center(self):
        return self.center_xy

    def _geometry(self):
        return {"kind": "image", "x": _round(self.center_xy[0]), "y": _round(self.center_xy[1]), "img": self.image.ID}


# --- Internal helpers ---

def _require_app():
    if not _LOADED:
        raise EasyAppError("You must call easy_app.load_app() at the start of your program, before making anything else.")


def _pick_canvas(canvas):
    """The canvas to draw on: the one that was asked for, or the newest one."""
    _require_app()
    if canvas is None:
        with _SCENE_LOCK:
            for widget in reversed(list(_WIDGETS.values())):
                if isinstance(widget, Canvas):
                    return widget
        raise EasyAppError("Make a canvas before you draw on it, like easy_app.Canvas(600, 600).")
    if not isinstance(canvas, Canvas) or canvas._erased:
        raise EasyAppError("canvas must be a Canvas that is in your app, like canvas=my_canvas.")
    return canvas


def _check_size(value, name):
    if not _is_number(value) or value < 0:
        raise EasyAppError(name + " must be a number that is 0 or more, not " + repr(value) + ".")
    return value


def _check_align(value):
    if value not in _ALIGNS:
        raise EasyAppError("align must be \"left\", \"center\", \"right\", or \"stretch\", not " + repr(value) + ".")
    return value


def _change_app(name, value):
    _require_app()
    with _SCENE_LOCK:
        _APP[name] = value
        _broadcast({"type": "app", "app": _app_dict()})


def _new_id():
    global _NEXT_ID
    with _SCENE_LOCK:
        _NEXT_ID += 1
        return _NEXT_ID


def _is_number(value):
    return isinstance(value, (int, float)) and not isinstance(value, bool)


def _check_number(value, name):
    if not _is_number(value):
        raise EasyAppError(name + " must be a number, not " + repr(value) + ".")
    return value


def _check_point(value, name):
    if not isinstance(value, (tuple, list)) or len(value) != 2 or not all(_is_number(v) for v in value):
        raise EasyAppError(name + " must be an (x, y) coordinate, like " + name + " = (100, 200).")
    return tuple(value)


def _check_points(value):
    if not isinstance(value, (tuple, list)):
        raise EasyAppError("points_list must be a list of numbers, like [50, 210, 180, 250, 300, 210].")
    points = []
    for item in value:
        if isinstance(item, (tuple, list)):
            points.extend(_check_point(item, "Each point"))
        elif _is_number(item):
            points.append(item)
        else:
            raise EasyAppError("points_list must be a list of numbers, like [50, 210, 180, 250, 300, 210].")
    if len(points) % 2 != 0:
        raise POINTS_LIST_ERROR
    if len(points) < 4:
        raise EasyAppError("points_list needs at least 2 points (4 numbers).")
    return points


def _check_color(value, name):
    if isinstance(value, (tuple, list)):
        return rgb_convert(value)
    if not isinstance(value, str):
        raise EasyAppError(name + " must be a color name, a hex value like \"#FF0000\", or an RGB tuple like (255, 0, 0).")
    return value


def _check_handler(handler):
    if not callable(handler):
        raise EasyAppError("The handler must be the name of a function without parentheses, "
                           "like my_function and not my_function().")


def _css_color(color):
    """Turns a Tkinter style color into a color the browser understands."""
    if color is None or color == "":
        return "none"
    color = color.strip()
    if color.startswith("#"):
        digits = color[1:]
        if len(digits) in (9, 12):
            size = len(digits) // 3
            return "#" + "".join(digits[i * size:i * size + 2] for i in range(3))
        return color
    name = color.replace(" ", "").lower()
    gray = re.fullmatch(r"gr[ae]y(\d{1,3})", name)
    if gray and int(gray.group(1)) <= 100:
        return "#%02x%02x%02x" % ((round(int(gray.group(1)) * 2.55),) * 3)
    shade = re.fullmatch(r"([a-z]+)[1-4]", name)     # Tkinter shades, like "SkyBlue1"
    return shade.group(1) if shade else name


def _border_width(border_color, border_width):
    if border_color is None or border_color == "":
        return 0
    return max(border_width, 1)


def _dash_list(dashes):
    return None if dashes is None else list(dashes)


def _round(value):
    value = round(value, 3)
    return int(value) if value == int(value) else value


def _round_list(values):
    return [_round(v) for v in values]


def _average_point(points):
    xs = points[0::2]
    ys = points[1::2]
    return (sum(xs) / len(xs), sum(ys) / len(ys))


def _program_dir():
    main = sys.modules.get("__main__")
    path = getattr(main, "__file__", None)
    if path:
        return os.path.dirname(os.path.abspath(path))
    return os.getcwd()


def _sniff_image_type(data):
    """Guesses an image's type from its first bytes, for servers that do not say."""
    if data.startswith(b"\x89PNG\r\n\x1a\n"):
        return "image/png"
    if data.startswith((b"GIF87a", b"GIF89a")):
        return "image/gif"
    if data.startswith(b"\xff\xd8\xff"):
        return "image/jpeg"
    if data[0:4] == b"RIFF" and data[8:12] == b"WEBP":
        return "image/webp"
    if data.startswith(b"BM"):
        return "image/bmp"
    if b"<svg" in data[:1024].lower():
        return "image/svg+xml"
    return None


def _is_url(filename):
    return isinstance(filename, str) and filename.strip().lower().startswith(("http://", "https://"))


def _find_file(filename):
    for folder in (os.getcwd(), _program_dir()):
        path = os.path.join(folder, filename)
        if os.path.isfile(path):
            return path
    raise EasyAppError("Could not find the file \"" + str(filename) + "\". "
                        "Make sure it is in the same folder as your program.")


# --- Events ---

_EVENT_TYPES = {
    "Button": "down", "ButtonPress": "down", "ButtonRelease": "up", "Motion": "move",
    "Key": "keydown", "KeyPress": "keydown", "KeyRelease": "keyup",
    "Enter": "enter", "Leave": "leave", "FocusIn": "focusin", "FocusOut": "focusout",
    "MouseWheel": "wheel",
}
_MODIFIERS = {"Shift": "Shift", "Control": "Control", "Alt": "Alt", "Option": "Alt", "Meta": "Meta", "Command": "Meta"}
# Browser key names -> Tkinter key symbols
_KEY_KEYSYMS = {
    "ArrowUp": "Up", "ArrowDown": "Down", "ArrowLeft": "Left", "ArrowRight": "Right",
    "Enter": "Return", "Escape": "Escape", "Backspace": "BackSpace", "Tab": "Tab", "Delete": "Delete",
    "Home": "Home", "End": "End", "PageUp": "Prior", "PageDown": "Next", "Insert": "Insert",
    "CapsLock": "Caps_Lock",
}
# Typed characters -> Tkinter key symbols
_CHAR_KEYSYMS = {
    " ": "space", "!": "exclam", "\"": "quotedbl", "#": "numbersign", "$": "dollar", "%": "percent",
    "&": "ampersand", "'": "apostrophe", "(": "parenleft", ")": "parenright", "*": "asterisk", "+": "plus",
    ",": "comma", "-": "minus", ".": "period", "/": "slash", ":": "colon", ";": "semicolon", "<": "less",
    "=": "equal", ">": "greater", "?": "question", "@": "at", "[": "bracketleft", "\\": "backslash",
    "]": "bracketright", "^": "asciicircum", "_": "underscore", "`": "grave", "{": "braceleft", "|": "bar",
    "}": "braceright", "~": "asciitilde",
}
_KEYSYM_ALIASES = {"Page_Up": "Prior", "Page_Down": "Next", "Enter": "Return", "Esc": "Escape"}
_KNOWN_KEYSYMS = (set(_KEY_KEYSYMS.values()) | set(_CHAR_KEYSYMS.values())
                  | {side for key in ("Shift", "Control", "Alt", "Meta") for side in (key + "_L", key + "_R")}
                  | {"F" + str(n) for n in range(1, 25)})


def _parse_event(sequence):
    """Turns a Tkinter event string like "<Button-1>" into something the browser can match."""
    error = EasyAppError("\"" + str(sequence) + "\" is not an event Easy App understands. "
                          "Try something like \"<Button-1>\", \"<Key>\", or \"<Up>\".")
    if not isinstance(sequence, str) or sequence == "":
        raise error
    if not (sequence.startswith("<") and sequence.endswith(">")):
        if len(sequence) == 1:
            return {"t": "keydown", "b": 0, "drag": 0, "k": _CHAR_KEYSYMS.get(sequence, sequence), "m": []}
        raise error
    tokens = sequence[1:-1].split("-")
    if "" in tokens:
        raise error
    modifiers = []
    clicks = 1
    drag = 0
    i = 0
    while i < len(tokens) - 1:
        token = tokens[i]
        if token in _MODIFIERS:
            modifiers.append(_MODIFIERS[token])
        elif token == "Double":
            clicks = 2
        elif token == "Triple":
            clicks = 3
        elif re.fullmatch(r"(B|Button)[1-3]", token):
            drag = int(token[-1])
        else:
            break
        i += 1
    rest = tokens[i:]
    if len(rest) > 2:
        raise error
    if rest[0] in _EVENT_TYPES:
        kind = _EVENT_TYPES[rest[0]]
        detail = rest[1] if len(rest) == 2 else None
    elif len(rest) == 1:
        detail = rest[0]
        kind = "down" if detail.isdigit() else "keydown"
    else:
        raise error
    spec = {"t": kind, "b": 0, "drag": drag, "k": None, "m": modifiers}
    if kind in ("down", "up"):
        if detail is not None:
            if not detail.isdigit() or not 1 <= int(detail) <= 5:
                raise error
            spec["b"] = int(detail)
        if clicks > 1:
            if kind != "down":
                raise error
            spec["t"] = "double" if clicks == 2 else "triple"
    elif kind in ("keydown", "keyup"):
        if detail is not None:
            keysym = _CHAR_KEYSYMS.get(detail, _KEYSYM_ALIASES.get(detail, detail))
            if len(keysym) != 1 and keysym not in _KNOWN_KEYSYMS:
                raise error
            spec["k"] = keysym
    elif detail is not None:
        raise error
    return spec


# --- Running handlers and timers ---

def _wants_event(handler, offer):
    """
    Handlers can be written with or without an event parameter.
    With offer, a handler gets the event if it has room for one.  Without it, only if it needs one,
    so extra parameters with default values, like lambda number=number: ..., are left alone.
    """
    try:
        parameters = inspect.signature(handler).parameters.values()
    except (TypeError, ValueError):
        return True
    if any(p.kind == p.VAR_POSITIONAL for p in parameters):
        return True
    spots = [p for p in parameters if p.kind in (p.POSITIONAL_ONLY, p.POSITIONAL_OR_KEYWORD)]
    return any(offer or p.default is p.empty for p in spots)


def _run_later(key, handler, event, offer):
    """Lines up a handler.  Jobs with the same key replace each other, so a slow program does not fall behind."""
    def job():
        if _wants_event(handler, offer):
            handler(event)
        else:
            handler()

    with _WAKE:
        if key is not None:
            for i in range(len(_JOBS) - 1, -1, -1):
                if _JOBS[i][0] is None:
                    break
                if _JOBS[i][0] == key:
                    del _JOBS[i]
                    break
        _JOBS.append((key, job))
        _WAKE.notify_all()


def _next_job(timer_first):
    """Waits for the next handler or timer to run."""
    with _WAKE:
        while True:
            while _TIMERS and not _TIMERS[0][2].running:
                heapq.heappop(_TIMERS)
            wait = _TIMERS[0][0] - time.monotonic() if _TIMERS and _TIMERS_ON else None
            timer_due = wait is not None and wait <= 0
            if timer_due and (timer_first or not _JOBS):
                return heapq.heappop(_TIMERS)[2]._run, True
            if _JOBS:
                return _JOBS.popleft()[1], False
            _WAKE.wait(wait)


def _work():
    was_timer = False
    while True:
        job, was_timer = _next_job(not was_timer)
        try:
            job()
        except SystemExit:
            _STOP.set()
        except Exception:
            traceback.print_exc()


def _receive(body):
    """Handles everything the person did in the browser, in order."""
    if body.get("run") != _RUN_ID:
        return
    for item in body.get("items") or []:
        if item.get("type") == "event":
            _receive_event(item)
        elif item.get("type") == "use":
            _receive_use(item)


def _receive_event(item):
    target, index = item.get("target"), item.get("index")
    with _SCENE_LOCK:
        thing = None if target == 0 else _OBJECTS.get(target)
        if target != 0 and thing is None:
            return
        bindings = _APP_EVENTS if thing is None else thing._events
        if not isinstance(index, int) or not 0 <= index < len(bindings):
            return
        spec, handler = bindings[index]
    key = (target, index) if item.get("coalesce") else None
    _run_later(key, handler, Event(spec, item.get("event") or {}, thing), True)


def _receive_use(item):
    with _SCENE_LOCK:
        widget = _WIDGETS.get(item.get("target"))
        # A different rev means the program changed the value before it heard about this.
        if not isinstance(widget, _Control) or not widget.enabled or item.get("rev") != widget._rev:
            return
        if not widget._use(item.get("value")):
            return
        handler = widget.handler
    if handler is not None:
        clicked = isinstance(widget, Button)
        event = Event({"t": "click" if clicked else "change"}, item.get("event") or {}, widget)
        _run_later(None if clicked else ("use", widget.ID), handler, event, False)


def _ask(style, text, title, buttons, **more):
    """Shows a dialog in the browser and waits for the answer."""
    _require_app()
    if _SERVER is None:
        raise EasyAppError("Easy App could not start its web server, so it cannot show messages.")
    message = {"type": "dialog", "style": style, "text": str(text), "title": str(title), "buttons": buttons,
               "input": None, "value": "", "accept": "", "min": None, "max": None}
    message.update(more)
    answer = queue.Queue()
    with _SCENE_LOCK:
        token = message["token"] = _new_id()
        _WAITING[token] = message
        _ANSWERS[token] = answer
        _broadcast(message)
    try:
        while True:
            try:
                return answer.get(timeout=0.2)
            except queue.Empty:
                if _STOP.is_set() or _tab_closed():
                    sys.exit()
    finally:
        with _SCENE_LOCK:
            _WAITING.pop(token, None)
            _ANSWERS.pop(token, None)
            _broadcast({"type": "dialogDone", "token": token})


def _ask_number(kind, convert, text, title, value, smallest, biggest):
    for number, name in ((smallest, "min"), (biggest, "max")):
        if number is not None:
            _check_number(number, name)
    answer = _ask("ask", text, title, ["OK", "Cancel"], input=kind, value=str(value), min=smallest, max=biggest)
    return convert(answer["value"]) if answer["button"] == "OK" else None


# --- Talking to the browser ---

def _app_dict():
    return dict(_APP, background=_css_color(_APP["background"]), events=[spec for spec, _ in _APP_EVENTS])


def _snapshot(saved=False):
    widgets = []
    for widget in _WIDGETS.values():
        data = widget._to_dict()
        if isinstance(widget, Canvas):
            data["shapes"] = [shape._to_dict() for shape in widget._shapes.values()]
        if saved and isinstance(widget, TextBox) and widget.password:
            data["value"] = ""      # Never write a password to index.html.
        widgets.append(data)
    return {"run": _RUN_ID, "app": _app_dict(), "widgets": widgets, "images": dict(_IMAGES)}


def _broadcast(message):
    with _SCENE_LOCK:
        for client in _CLIENTS:
            client.put(message)


def _add_client():
    global _CONNECTED_BEFORE
    client = queue.Queue()
    with _SCENE_LOCK:
        _CONNECTED_BEFORE = True
        client.put({"type": "scene", "scene": _snapshot()})
        if _APP.get("focus") in _WIDGETS:
            client.put({"type": "focus", "id": _APP["focus"]})
        for message in _WAITING.values():
            client.put(message)
        while _DOWNLOADS:
            client.put(_DOWNLOADS.pop(0))
        _CLIENTS.add(client)
    return client


def _remove_client(client):
    global _LAST_SEEN
    with _SCENE_LOCK:
        _CLIENTS.discard(client)
        _LAST_SEEN = time.monotonic()


def _tab_closed():
    """True once every browser tab with the app has been closed for 3 seconds."""
    with _SCENE_LOCK:
        saving = any(message["type"] == "save" for message in _WAITING.values())
        return _CONNECTED_BEFORE and not _CLIENTS and not saving and time.monotonic() - _LAST_SEEN > 3


def _receive_save(body):
    with _SCENE_LOCK:
        message = _WAITING.pop(body.get("token"), None)
    data = str(body.get("data", ""))
    if message is None or message["type"] != "save" or "," not in data:
        return
    path = os.path.join(_OUT_DIR, message["name"] + ".png")
    with open(path, "wb") as file:
        file.write(base64.b64decode(data.split(",", 1)[1]))
    print("Saved " + path)


def _receive_answer(body):
    with _SCENE_LOCK:
        answer = _ANSWERS.get(body.get("token"))
    if body.get("run") == _RUN_ID and answer is not None and isinstance(body.get("answer"), dict):
        answer.put(body["answer"])


class _Server(ThreadingHTTPServer):
    daemon_threads = True
    # On Windows, reusing an address would let two programs share a port.
    allow_reuse_address = os.name != "nt"

    def handle_error(self, request, client_address):
        if not isinstance(sys.exc_info()[1], OSError):      # Closed tabs are not worth reporting.
            super().handle_error(request, client_address)


class _RequestHandler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    disable_nagle_algorithm = True

    def log_message(self, format, *args):
        pass

    def _allowed(self):
        """Only the app's own page may talk to the program: the live page or the saved index.html file."""
        origin = self.headers.get("Origin")
        if origin == "null":
            return True
        if self.headers.get("Sec-Fetch-Site") is not None:
            return self.headers["Sec-Fetch-Site"] in ("same-origin", "none")
        return origin is None or urllib.parse.urlsplit(origin).netloc == self.headers.get("Host")

    def _cors(self):
        if self.headers.get("Origin") == "null":
            self.send_header("Access-Control-Allow-Origin", "null")
            self.send_header("Access-Control-Allow-Headers", "Content-Type")
            self.send_header("Access-Control-Allow-Private-Network", "true")

    def _send(self, status, body=b"", mime=None):
        self.send_response(status)
        self._cors()
        if mime is not None:
            self.send_header("Content-Type", mime)
            self.send_header("Cache-Control", "no-store")
        if status != 204:
            self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_OPTIONS(self):
        self._send(204)

    def do_GET(self):
        path = self.path.split("?")[0]
        if path in ("/", "/index.html"):
            with _SCENE_LOCK:
                html = _build_html(live=True)
            self._send(200, html.encode("utf-8"), "text/html; charset=utf-8")
        elif not self._allowed():
            self._send(403)
        elif path == "/events":
            self._stream()
        elif path == "/image":
            self._send_image()
        else:
            self._send(404)

    def _send_image(self):
        """Downloads an internet image for the browser when the image's site will not share it with the page."""
        query = urllib.parse.parse_qs(urllib.parse.urlsplit(self.path).query)
        with _SCENE_LOCK:
            src = next((src for ID, src in _IMAGES.items() if str(ID) == query.get("id", [""])[0]), None)
        if src is None or not _is_url(src):
            self._send(404)
            return
        try:
            data, mime = ImageFile._download(src)
        except EasyAppError as error:
            print(error)
            self._send(502)
            return
        self._send(200, data, mime)

    def do_POST(self):
        path = self.path.split("?")[0]
        try:
            body = json.loads(self.rfile.read(int(self.headers.get("Content-Length", 0))) or b"{}")
        except ValueError:
            self._send(400)
            return
        actions = {"/send": _receive, "/answer": _receive_answer, "/save": _receive_save}
        if not self._allowed():
            self._send(403)
        elif path not in actions or not isinstance(body, dict):
            self._send(404)
        else:
            actions[path](body)
            self._send(204)

    def _stream(self):
        """Server-sent events: pushes changes to the browser as they happen."""
        self.close_connection = True
        self.send_response(200)
        self._cors()
        self.send_header("Content-Type", "text/event-stream")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Connection", "close")
        self.end_headers()
        client = _add_client()
        try:
            self.wfile.write(b"retry: 1000\n\n")
            while True:
                try:
                    messages = [client.get(timeout=1)]
                except queue.Empty:
                    self.wfile.write(b": ping\n\n")
                    continue
                while True:
                    try:
                        messages.append(client.get_nowait())
                    except queue.Empty:
                        break
                self.wfile.write(b"data: " + json.dumps(messages).encode("utf-8") + b"\n\n")
        except OSError:
            pass
        finally:
            _remove_client(client)


def _start_server(port):
    global _SERVER, _PORT
    if _SERVER is not None:
        return
    for attempt in range(20):
        try:
            _SERVER = _Server(("127.0.0.1", port + attempt), _RequestHandler)
            break
        except OSError:
            continue
    if _SERVER is None:
        print("Easy App could not start its web server, so your app will not work. "
              "Try a different port, like easy_app.load_app(port=9000).")
        return
    _PORT = _SERVER.server_address[1]
    threading.Thread(target=_SERVER.serve_forever, daemon=True).start()


def _live_url():
    return "http://localhost:" + str(_PORT) + "/"


def _open_browser():
    # Give a tab left open from an earlier run a moment to reconnect first.
    time.sleep(1.5)
    with _SCENE_LOCK:
        if _CLIENTS:
            return
    try:
        webbrowser.open(_live_url())
    except Exception:
        pass


def _write_html():
    """Saves what the app looks like to index.html, next to your program."""
    if not _LOADED:
        return
    with _SCENE_LOCK:
        html = _build_html(live=False)
    path = os.path.join(_OUT_DIR, HTML_FILE)
    try:
        with open(path + ".tmp", "w", encoding="utf-8") as file:
            file.write(html)
        os.replace(path + ".tmp", path)
    except OSError as error:
        print("Easy App could not write " + path + ": " + str(error))


atexit.register(_write_html)


def _build_html(live):
    server = "" if live else None if _PORT is None else "http://localhost:" + str(_PORT)
    data = {
        "config": {"server": server, "keys": _KEY_KEYSYMS, "chars": _CHAR_KEYSYMS, "version": VERSION},
        "scene": _snapshot(saved=not live),
    }
    return _HTML_TEMPLATE.replace("__EASY_APP_DATA__", json.dumps(data).replace("<", "\\u003c"))


# The page below is made from page/page.html by page/sync_page.py.
_HTML_TEMPLATE = r'''<!DOCTYPE html>
<!-- Made with Easy App - https://easy-app.joemazzone.net/ -->
<!-- This file is rewritten every time your program runs. -->
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Easy App</title>
<link rel="icon" href="data:,">
<style>
  :root { --blue: #07649E; --ink: #1d2733; --line: #aab4bf; }
  * { box-sizing: border-box; }
  body { margin: 0; min-height: 100vh; color: var(--ink);
         font: 12pt/1.4 system-ui, -apple-system, "Segoe UI", Roboto, Arial, sans-serif; }
  .box { display: flex; flex-direction: column; min-width: 0; }
  .grid { display: grid; align-items: center; max-width: 100%; }
  [data-widget] { max-width: 100%; }
  [data-widget].off { display: none !important; }
  button, input, select, textarea { font: inherit; }
  .label { white-space: pre-wrap; overflow-wrap: anywhere; }
  .label.filled { padding: 4px 10px; border-radius: 6px; }
  .label img, .button img { display: block; margin: 0 auto; max-width: 100%; object-fit: contain; }
  .button { color: #fff; background: var(--blue); border: 0; border-radius: 8px; padding: 8px 16px;
            font-weight: 600; cursor: pointer; white-space: pre-wrap; }
  .button.picture { padding: 4px; background: transparent; color: inherit; }
  .button:hover:enabled { filter: brightness(1.12); }
  .button:active:enabled { transform: translateY(1px); }
  .field { color: var(--ink); background: #fff; border: 1px solid var(--line); border-radius: 8px; padding: 7px 10px; }
  input.field, select.field { width: 220px; }
  select.dropdown { width: auto; }
  textarea.field { width: 360px; height: 160px; }
  select.list { height: 180px; padding: 4px; }
  select.list option { padding: 4px 8px; border-radius: 4px; }
  .choice { display: flex; align-items: center; gap: 8px; cursor: pointer; }
  .choice input { width: 18px; height: 18px; margin: 0; flex: none; accent-color: var(--blue); }
  .radios { display: flex; flex-direction: column; gap: 6px; }
  .slider { display: flex; align-items: center; gap: 10px; width: 260px; }
  .slider input { flex: 1; min-width: 0; margin: 0; accent-color: var(--blue); }
  .slider output { min-width: 2.5em; text-align: right; font-variant-numeric: tabular-nums; }
  .slider.vertical { flex-direction: column; width: auto; height: 220px; }
  .slider.vertical input { writing-mode: vertical-lr; direction: rtl; min-height: 0; }
  .slider.vertical output { text-align: center; }
  .canvas { display: block; flex: none; height: auto; touch-action: none; user-select: none; -webkit-user-select: none; }
  :disabled { cursor: not-allowed; }
  .button:disabled, .field:disabled, .choice:has(:disabled), .slider:has(:disabled) { opacity: .5; }
  :focus-visible { outline: 3px solid #5bb1e6; outline-offset: 2px; }
  dialog { width: min(420px, calc(100vw - 32px)); padding: 20px; border: 0; border-radius: 12px; color: var(--ink);
           background: #fff; box-shadow: 0 12px 40px rgba(0,0,0,.35); font-size: 12pt; }
  dialog::backdrop { background: rgba(15,25,35,.45); }
  dialog h2 { margin: 0 0 8px; font-size: 14pt; line-height: 1.3; }
  dialog p { margin: 0 0 16px; white-space: pre-wrap; overflow-wrap: anywhere; }
  dialog.warning { border-top: 6px solid #e0a100; }
  dialog.error { border-top: 6px solid #E32636; }
  dialog input { width: 100% !important; }
  dialog .problem { min-height: 1.4em; margin: 6px 0 8px; color: #b3131f; font-size: 11pt; }
  dialog .buttons { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 8px; }
  dialog .second { color: var(--ink); background: #e3e8ed; }
  #offline { position: fixed; left: 50%; bottom: 16px; transform: translateX(-50%); padding: 8px 16px; border-radius: 999px;
             color: #fff; background: var(--ink); font-size: 11pt; box-shadow: 0 2px 10px rgba(0,0,0,.3); }
</style>
</head>
<body>
<main id="app" class="box"></main>
<div id="offline" role="status" hidden>Your program is not running. Run it again to use this app.</div>
<script type="application/json" id="easy-app-data">__EASY_APP_DATA__</script>
<script>
(function () {
  "use strict";
  const NS = "http://www.w3.org/2000/svg";
  const DATA = JSON.parse(document.getElementById("easy-app-data").textContent);
  const CFG = DATA.config;
  const APP = 0;             // the target number of events set up for the whole app
  const $ = (id) => document.getElementById(id);

  let scene = { run: null, events: [], images: {}, app: {} };
  let live = false;
  const boxes = new Map();   // app or frame id -> { node, grid, app or frame settings }
  const widgets = new Map(); // widget id -> { data, node, rev, ... }
  const boards = new Map();  // canvas id -> { node, background, layer, shapes, nodes, topId }
  const shapeBoards = new Map(); // shape id -> its board
  const imageSizes = {};     // image id -> [width, height]
  const imageLoads = {};     // image id -> Promise
  const dialogs = new Map(); // token -> dialog element

  function el(tag, attrs) {
    const node = document.createElementNS(NS, tag);
    for (const key in attrs) {
      if (attrs[key] !== null && attrs[key] !== undefined) node.setAttribute(key, attrs[key]);
    }
    return node;
  }

  // ---------- Drawing ----------

  function strokeAttrs(s) {
    const on = s.stroke && s.stroke !== "none" && s.strokeWidth > 0;
    return {
      stroke: on ? s.stroke : "none",
      "stroke-width": on ? s.strokeWidth : null,
      "stroke-dasharray": on && s.dash ? s.dash.join(" ") : null,
    };
  }

  function arcPath(s) {
    const { cx, cy, rx, ry, start, extent } = s;
    if (extent === 0 || rx <= 0 || ry <= 0) return null;
    if (Math.abs(extent) >= 360) {
      return `M ${cx - rx} ${cy} A ${rx} ${ry} 0 1 0 ${cx + rx} ${cy} A ${rx} ${ry} 0 1 0 ${cx - rx} ${cy} Z`;
    }
    // Like Tkinter: angles start at 3 o'clock and positive sweeps go counterclockwise.
    const at = (deg) => [cx + rx * Math.cos(deg * Math.PI / 180), cy - ry * Math.sin(deg * Math.PI / 180)];
    const [x1, y1] = at(start), [x2, y2] = at(start + extent);
    const large = Math.abs(extent) > 180 ? 1 : 0, sweep = extent > 0 ? 0 : 1;
    const curve = `A ${rx} ${ry} 0 ${large} ${sweep} ${x2} ${y2}`;
    if (s.style === "pieslice") return `M ${cx} ${cy} L ${x1} ${y1} ${curve} Z`;
    if (s.style === "chord") return `M ${x1} ${y1} ${curve} Z`;
    return `M ${x1} ${y1} ${curve}`;
  }

  function arrowHead(tip, from, size) {
    // Returns [arrow polygon points, where the line should stop].
    const dx = tip[0] - from[0], dy = tip[1] - from[1];
    const len = Math.hypot(dx, dy) || 1, ux = dx / len, uy = dy / len;
    const back = Math.min(size, len);
    const base = [tip[0] - ux * back, tip[1] - uy * back];
    const half = size * 0.45;
    const pts = [tip, [base[0] - uy * half, base[1] + ux * half], [base[0] + uy * half, base[1] - ux * half]];
    return [pts.map((p) => p.join(",")).join(" "), base];
  }

  function buildLine(s, g) {
    const pts = [];
    for (let i = 0; i + 1 < s.points.length; i += 2) pts.push([s.points[i], s.points[i + 1]]);
    if (pts.length < 2) return;
    const size = Math.max(10, s.width * 3);
    const heads = [];
    if (s.arrowEnd) {
      const [poly, base] = arrowHead(pts[pts.length - 1], pts[pts.length - 2], size);
      heads.push(poly); pts[pts.length - 1] = base;
    }
    if (s.arrowStart) {
      const [poly, base] = arrowHead(pts[0], pts[1], size);
      heads.push(poly); pts[0] = base;
    }
    const round = s.style !== "cut";
    g.append(el("polyline", {
      points: pts.map((p) => p.join(",")).join(" "), fill: "none", stroke: s.color, "stroke-width": s.width,
      "stroke-linecap": round ? "round" : "butt", "stroke-linejoin": round ? "round" : "bevel",
      "stroke-dasharray": s.dash ? s.dash.join(" ") : null,
    }));
    for (const poly of heads) g.append(el("polygon", { points: poly, fill: s.color }));
  }

  function buildText(s, g) {
    const decorations = [s.underline && "underline", s.strike && "line-through"].filter(Boolean).join(" ");
    const text = el("text", {
      x: s.x, y: s.y, fill: s.color, "font-family": s.font,
      "font-size": s.size < 0 ? -s.size + "px" : s.size + "pt",
      "font-weight": s.bold ? "bold" : null, "font-style": s.italic ? "italic" : null,
      "text-decoration": decorations || null, "text-anchor": "middle", "dominant-baseline": "central",
      style: "white-space: pre",
    });
    const lines = String(s.text).split("\n");
    if (lines.length === 1) {
      text.textContent = lines[0];
    } else {
      lines.forEach((line, i) => {
        const span = el("tspan", { x: s.x, dy: i === 0 ? -(lines.length - 1) * 0.6 + "em" : "1.2em" });
        span.textContent = line;
        text.append(span);
      });
    }
    g.append(text);
  }

  function transformOf(s) {
    const transform = [];
    if (s.offset[0] || s.offset[1]) transform.push(`translate(${s.offset[0]} ${s.offset[1]})`);
    if (s.angle) transform.push(`rotate(${s.angle} ${s.anchor[0]} ${s.anchor[1]})`);
    return transform.join(" ");
  }

  function build(s, images) {
    const g = el("g", { "data-id": s.id, transform: transformOf(s) || null, display: s.visible ? null : "none" });
    if (s.kind === "polygon") {
      const points = [];
      for (let i = 0; i + 1 < s.points.length; i += 2) points.push(s.points[i] + "," + s.points[i + 1]);
      g.append(el("polygon", Object.assign({ points: points.join(" "), fill: s.fill }, strokeAttrs(s))));
    } else if (s.kind === "ellipse") {
      g.append(el("ellipse", Object.assign({ cx: s.cx, cy: s.cy, rx: s.rx, ry: s.ry, fill: s.fill }, strokeAttrs(s))));
    } else if (s.kind === "arc") {
      const d = arcPath(s);
      if (d) g.append(el("path", Object.assign({ d: d, fill: s.fill }, strokeAttrs(s))));
    } else if (s.kind === "line") {
      buildLine(s, g);
    } else if (s.kind === "text") {
      buildText(s, g);
    } else if (s.kind === "image") {
      const size = imageSizes[s.img], src = images[s.img];
      if (size && src) {
        g.append(el("image", { href: src, x: s.x - size[0] / 2, y: s.y - size[1] / 2, width: size[0], height: size[1] }));
      }
    }
    return g;
  }

  // Moves a picture that is already on the canvas, so sprites do not flicker while they are animated.
  function updateImage(g, s) {
    const picture = g.firstChild, size = imageSizes[s.img], src = scene.images[s.img];
    if (!picture || !size || !src) return false;
    if (picture.getAttribute("href") !== src) picture.setAttribute("href", src);
    const place = { x: s.x - size[0] / 2, y: s.y - size[1] / 2, width: size[0], height: size[1] };
    for (const key in place) picture.setAttribute(key, place[key]);
    g.setAttribute("transform", transformOf(s));
    if (s.visible) g.removeAttribute("display"); else g.setAttribute("display", "none");
    return true;
  }

  function loadImage(id, src) {
    if (!imageLoads[id]) {
      imageLoads[id] = new Promise((resolve) => {
        const img = new Image();
        img.onload = () => {
          imageSizes[id] = [img.naturalWidth || 150, img.naturalHeight || 150];
          for (const board of boards.values()) {
            for (const s of board.shapes.values()) if (s.kind === "image" && s.img == id) draw(board, s);
          }
          resolve();
        };
        img.onerror = () => resolve();
        img.src = src;
      });
    }
    return imageLoads[id];
  }

  function draw(board, s) {
    const old = board.nodes.get(s.id);
    if (old && s.kind === "image" && updateImage(old, s)) return;
    const node = build(s, scene.images);
    if (old) {
      old.replaceWith(node);
    } else {
      // Shapes stay in the order they were made, like layers.
      let before = null;
      if (s.id < board.topId) {
        for (const [id, other] of board.nodes) if (id > s.id && (!before || id < Number(before.dataset.id))) before = other;
      }
      board.topId = Math.max(board.topId, s.id);
      board.layer.insertBefore(node, before);
    }
    board.nodes.set(s.id, node);
  }

  function putShape(canvasId, s) {
    const board = boards.get(canvasId);
    if (!board) return;
    board.shapes.set(s.id, s);
    shapeBoards.set(s.id, board);
    draw(board, s);
  }

  function eraseShape(id) {
    const board = shapeBoards.get(id);
    if (!board) return;
    const node = board.nodes.get(id);
    if (node) node.remove();
    board.nodes.delete(id);
    board.shapes.delete(id);
    shapeBoards.delete(id);
  }

  // ---------- Widgets ----------

  function make(tag, className, children) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    node.append(...(children || []));
    return node;
  }

  const px = (value) => (value === null || value === undefined ? "" : value + "px");

  // Picks dark or light text, whichever is easier to read on a background color.
  const probe = document.createElement("canvas").getContext("2d", { willReadFrequently: true });
  const inks = {};
  function ink(color) {
    if (!inks[color]) {
      probe.fillStyle = "#fff";
      probe.fillRect(0, 0, 1, 1);
      probe.fillStyle = color;
      probe.fillRect(0, 0, 1, 1);
      const [r, g, b] = [...probe.getImageData(0, 0, 1, 1).data].map((v) => (v /= 255) <= 0.04045 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4);
      inks[color] = 0.2126 * r + 0.7152 * g + 0.0722 * b > 0.22 ? "#1d2733" : "#ffffff";
    }
    return inks[color];
  }

  // Shows an optional picture and text inside a Label or Button.
  function face(item, w) {
    if (w.image !== null) {
      if (!item.img) { item.img = make("img"); item.img.alt = ""; item.node.prepend(item.img); }
      const src = scene.images[w.image];
      if (item.img.src !== src) item.img.src = src;
      item.img.alt = w.text ? "" : "picture";
      item.img.style.width = px(w.width);
      item.img.style.height = px(w.height);
    } else if (item.img) {
      item.img.remove();
      item.img = null;
    }
    item.words.textContent = w.text;
  }

  function options(select, w) {
    const nodes = w.options.map((text, i) => new Option(text, i));
    if (w.placeholder !== undefined) {
      const first = new Option(w.placeholder, -1);
      first.hidden = first.disabled = true;
      nodes.unshift(first);
    }
    select.replaceChildren(...nodes);
    select.value = String(w.value);
  }

  const use = (item, value, coalesce, e) => {
    const ev = e ? { x: Math.round(e.offsetX || 0), y: Math.round(e.offsetY || 0), x_root: Math.round(e.screenX || 0), y_root: Math.round(e.screenY || 0) } : {};
    send({ type: "use", target: item.data.id, rev: item.rev, value: value, event: ev, coalesce: coalesce });
  };
  // After a mouse click the keyboard goes back to the app, so the space bar and arrow keys can control a game.
  let usingMouse = false;
  const letGo = (node) => { if (usingMouse) node.blur(); };

  // For each kind of widget: how to make it, and how to show new values from Python.
  // "value" only runs when Python changed the value, so it never erases what is being typed.
  const KINDS = {
    label: {
      make(item) { item.words = make("span"); return make("div", "label", [item.words]); },
      update(item, w) {
        face(item, w);
        item.node.classList.toggle("filled", w.style.background !== null || w.style.borderWidth > 0);
      },
    },
    button: {
      make(item) {
        item.words = make("span");
        const node = make("button", "button", [item.words]);
        node.type = "button";
        node.addEventListener("click", (e) => { use(item, null, false, e); if (e.detail) node.blur(); });
        return node;
      },
      update(item, w) {
        face(item, w);
        item.node.classList.toggle("picture", w.image !== null);
      },
    },
    textbox: {
      make(item) {
        const node = make("input", "field");
        node.autocomplete = "off";
        node.addEventListener("input", () => use(item, node.value, true));
        return node;
      },
      update(item, w) { item.node.type = w.password ? "password" : "text"; item.node.placeholder = w.placeholder; },
      value(item, w) { if (item.node.value !== w.value) item.node.value = w.value; },
    },
    textarea: {
      make(item) {
        const node = make("textarea", "field");
        node.addEventListener("input", () => use(item, node.value, true));
        return node;
      },
      update(item, w) { item.node.placeholder = w.placeholder; },
      value(item, w) {
        if (item.node.value === w.value) return;
        const atEnd = item.node.scrollTop + item.node.clientHeight >= item.node.scrollHeight - 4;
        item.node.value = w.value;
        if (atEnd) item.node.scrollTop = item.node.scrollHeight;
      },
    },
    checkbox: {
      make(item) {
        item.input = make("input");
        item.input.type = "checkbox";
        item.words = make("span");
        item.input.addEventListener("change", () => { use(item, item.input.checked, false); letGo(item.input); });
        return make("label", "choice", [item.input, item.words]);
      },
      update(item, w) { item.words.textContent = w.text; },
      value(item, w) { item.input.checked = w.value; },
    },
    radios: {
      make() { const node = make("div", "radios"); node.setAttribute("role", "radiogroup"); return node; },
      value(item, w) {
        item.node.replaceChildren(...w.options.map((text, i) => {
          const input = make("input");
          input.type = "radio";
          input.name = "radios-" + w.id;
          input.checked = i === w.value;
          input.addEventListener("change", () => { use(item, i, false); letGo(input); });
          return make("label", "choice", [input, make("span", "", [text])]);
        }));
      },
    },
    dropdown: {
      make(item) {
        const node = make("select", "field dropdown");
        node.addEventListener("change", () => { use(item, Number(node.value), false); letGo(node); });
        return node;
      },
      value(item, w) { options(item.node, w); },
    },
    listbox: {
      make(item) {
        const node = make("select", "field list");
        node.size = 8;
        node.addEventListener("change", () => { use(item, node.selectedIndex, false); letGo(node); });
        return node;
      },
      value(item, w) {
        const top = item.node.scrollTop, longer = w.options.length > item.node.length && item.node.length > 0;
        options(item.node, w);
        item.node.selectedIndex = w.value;
        item.node.scrollTop = longer && w.value < 0 ? item.node.scrollHeight : top;
      },
    },
    slider: {
      make(item) {
        item.input = make("input");
        item.input.type = "range";
        item.output = make("output");
        item.input.addEventListener("input", () => { item.output.textContent = item.input.value; use(item, Number(item.input.value), true); });
        item.input.addEventListener("change", () => letGo(item.input));
        return make("div", "slider", [item.input, item.output]);
      },
      update(item, w) {
        item.node.classList.toggle("vertical", w.vertical);
        item.output.hidden = !w.showValue;
      },
      value(item, w) {
        Object.assign(item.input, { min: w.start, max: w.end, step: w.step });
        item.input.value = w.value;
        item.output.textContent = w.value;
      },
    },
    frame: {
      make(item) { const node = make("div", "box"); boxes.set(item.data.id, { node: node, grid: null, settings: item.data }); return node; },
      update(item, w) { setBox(boxes.get(w.id), w); for (const box of boxes.values()) arrange(box); },
    },
    canvas: {
      make(item) {
        const node = el("svg", { class: "canvas", role: "img" });
        const background = el("rect", { x: 0, y: 0 }), layer = el("g", {});
        node.append(background, layer);
        boards.set(item.data.id, { node, background, layer, shapes: new Map(), nodes: new Map(), topId: 0 });
        return node;
      },
      update(item, w) {
        const board = boards.get(w.id);
        board.width = w.width;
        board.height = w.height;
        item.node.setAttribute("viewBox", `0 0 ${w.width} ${w.height}`);
        board.background.setAttribute("width", w.width);
        board.background.setAttribute("height", w.height);
        board.background.setAttribute("fill", w.color);
        for (const shape of w.shapes || []) putShape(w.id, shape);
      },
    },
  };

  function putWidget(w) {
    let item = widgets.get(w.id);
    if (!item) {
      item = { data: w, rev: null };
      item.node = KINDS[w.kind].make(item);
      item.node.dataset.widget = w.id;
      widgets.set(w.id, item);
    }
    item.data = w;
    if (KINDS[w.kind].update) KINDS[w.kind].update(item, w);
    if (item.rev !== w.rev) {
      item.rev = w.rev;
      if (KINDS[w.kind].value) KINDS[w.kind].value(item, w);
    }
    for (const control of [item.node, ...item.node.querySelectorAll(":scope > input, :scope > label > input")]) {
      if ("disabled" in control) control.disabled = !w.enabled;
    }
    item.node.classList.toggle("off", !w.visible);
    dress(item, w);
    place(item, w);
  }

  function dress(item, w) {
    const s = item.node.style, look = w.style;
    s.color = look.color || (look.background ? ink(look.background) : "");
    s.background = look.background || "";
    s.fontFamily = look.font ? `"${look.font.replace(/["\\]/g, "")}", system-ui, sans-serif` : "";
    s.fontSize = look.size === null ? "" : look.size + "pt";
    s.fontWeight = look.bold ? "bold" : "";
    s.fontStyle = look.italic ? "italic" : "";
    s.textDecoration = look.underline ? "underline" : "";
    s.border = look.borderWidth > 0 ? `${look.borderWidth}px solid ${look.borderColor}` : "";
    if (w.kind === "canvas" && look.borderWidth > 0) s.boxSizing = "content-box";
  }

  function removeWidget(id) {
    const item = widgets.get(id);
    if (!item) return;
    const board = boards.get(id);
    if (board) for (const shape of [...board.shapes.keys()]) eraseShape(shape);
    boards.delete(id);
    boxes.delete(id);
    widgets.delete(id);
    const box = item.box;
    item.node.remove();
    if (box) arrange(box);
  }

  // ---------- Layout ----------
  // The app and every frame stack their widgets from top to bottom.  Widgets with a row and column
  // share one grid, which sits in the stack where its first widget was made.

  const SIDES = { left: "start", center: "center", right: "end", stretch: "stretch" };

  // Widgets show in the order they were made.  Java's frame.add() sends a new order.
  const orderOf = (w) => (w.order === undefined ? w.id : w.order);

  function insertInOrder(parent, node, order) {
    node.dataset.order = order;
    let before = null;
    for (const child of parent.children) {
      if (child !== node && Number(child.dataset.order) > order) { before = child; break; }
    }
    if (node.parentNode !== parent || node.nextElementSibling !== before) parent.insertBefore(node, before);
  }

  function place(item, w) {
    const box = boxes.get(w.parent), last = item.box;
    if (!box) return;
    item.box = box;
    if (w.row === null) {
      insertInOrder(box.node, item.node, orderOf(w));
    } else {
      if (!box.grid) { box.grid = make("div", "grid"); insertInOrder(box.node, box.grid, orderOf(w)); }
      insertInOrder(box.grid, item.node, orderOf(w));
    }
    if (last && last !== box) arrange(last);
    arrange(box);
  }

  function setBox(box, settings) {
    box.settings = settings;
    box.node.style.gap = px(settings.spacing);
    box.node.style.padding = px(settings.padding);
    arrange(box);
  }

  // Widgets line up the way their frame does, or else the way the frame around it does.
  function sideOf(box) {
    const settings = box.settings;
    if (settings.parent === undefined || (settings.align && settings.align !== "stretch")) return settings.align;
    return sideOf(boxes.get(settings.parent));
  }

  function arrange(box) {
    const settings = box.settings, side = sideOf(box), grow = new Set();
    let last = 0;
    const each = (parent) => [...parent.children].filter((n) => n.dataset.widget).map((n) => widgets.get(Number(n.dataset.widget))).filter(Boolean);
    const members = box.grid ? each(box.grid) : [];
    for (const item of each(box.node).concat(members)) {
      const w = item.data, s = item.node.style, inGrid = w.row !== null, align = w.align || side;
      s.justifySelf = inGrid ? SIDES[align] : "";
      s.alignSelf = inGrid ? (w.kind === "frame" ? "start" : "") : SIDES[align];
      s.gridArea = inGrid ? `${w.row + 1} / ${w.column + 1} / span ${w.rowSpan} / span ${w.columnSpan}` : "";
      s.textAlign = w.kind === "label" ? (align === "stretch" ? (side === "stretch" ? "left" : side) : align) : "";
      const picture = w.image !== undefined && w.image !== null;
      s.width = w.kind === "label" && picture ? "" : px(picture ? null : w.width) || (align === "stretch" ? "100%" : "");
      s.height = w.kind === "canvas" || picture ? "" : px(w.height);
      if (inGrid) {
        last = Math.max(last, w.column + w.columnSpan);
        if (align === "stretch" && w.columnSpan === 1 && w.visible) grow.add(w.column);
      }
    }
    if (!box.grid) return;
    if (!members.length) { box.grid.remove(); box.grid = null; return; }
    insertInOrder(box.node, box.grid, Math.min(...members.map((item) => orderOf(item.data))));
    const s = box.grid.style;
    s.gap = px(settings.spacing);
    s.gridTemplateColumns = Array.from({ length: last }, (_, i) => (grow.has(i) ? "minmax(0, 1fr)" : "auto")).join(" ");
    s.alignSelf = grow.size ? "stretch" : SIDES[side];
  }

  function setApp(app) {
    scene.app = app;
    scene.events = app.events;
    document.title = app.title;
    document.body.style.background = app.background;
    document.body.style.color = ink(app.background);
    setBox(boxes.get(APP), app);
  }

  function setScene(s) {
    scene = { run: s.run, images: s.images, events: [], app: s.app };
    for (const map of [boxes, widgets, boards, shapeBoards]) map.clear();
    for (const token of [...dialogs.keys()]) closeDialog(token);
    held.clear();
    hover = [];
    press = null;
    $("app").replaceChildren();
    boxes.set(APP, { node: $("app"), grid: null, settings: s.app });
    for (const id in scene.images) loadImage(id, scene.images[id]);
    setApp(s.app);
    // Java programs can make a widget before the frame it goes in, so frames are found first.
    let waiting = s.widgets, ready;
    do {
      ready = waiting.filter((w) => boxes.has(w.parent));
      waiting = waiting.filter((w) => !boxes.has(w.parent));
      ready.forEach(putWidget);
    } while (ready.length);
  }

  function handle(msg) {
    if (msg.type === "scene") setScene(msg.scene);
    else if (msg.type === "app") setApp(msg.app);
    else if (msg.type === "widget") putWidget(msg.widget);
    else if (msg.type === "remove") removeWidget(msg.id);
    else if (msg.type === "shape") putShape(msg.canvas, msg.shape);
    else if (msg.type === "erase") eraseShape(msg.id);
    else if (msg.type === "image") { scene.images[msg.id] = msg.src; loadImage(msg.id, msg.src); }
    else if (msg.type === "focus") focusWidget(msg.id);
    else if (msg.type === "dialog") openDialog(msg);
    else if (msg.type === "dialogDone") closeDialog(msg.token);
    else if (msg.type === "download") download(msg);
    else if (msg.type === "save") toPNG(msg).then((data) => post("/save", { token: msg.token, data: data }));
  }

  function focusWidget(id) {
    const item = widgets.get(id);
    if (item) (item.input || item.node.querySelector("input") || item.node).focus();
  }

  // ---------- Dialogs and files ----------

  function closeDialog(token) {
    const node = dialogs.get(token);
    if (node) { dialogs.delete(token); node.close(); node.remove(); }
  }

  function openDialog(msg) {
    if (dialogs.has(msg.token)) return;
    releaseKeys();
    const node = make("dialog", msg.style), form = make("form");
    const text = make("p", "", [msg.text]);
    text.id = "dialog-text-" + msg.token;
    node.setAttribute("aria-describedby", text.id);
    if (msg.title) form.append(make("h2", "", [msg.title]));
    form.append(text);
    const problem = make("div", "problem");
    problem.setAttribute("role", "alert");
    let input = null;
    if (msg.input) {
      input = make("input", "field");
      input.setAttribute("aria-labelledby", text.id);
      if (msg.input === "file") { input.type = "file"; input.accept = msg.accept; }
      else { input.value = msg.value; input.autocomplete = "off"; }
      input.addEventListener("input", () => { problem.textContent = ""; });
      form.append(input, problem);
    }
    const answer = (value) => { post("/answer", { run: scene.run, token: msg.token, answer: value }).catch(() => {}); closeDialog(msg.token); };

    // Sends the first button's answer once what was typed makes sense.
    async function accept() {
      if (!input) return answer({ button: msg.buttons[0] });
      if (msg.input === "file") {
        const file = input.files[0];
        if (!file) { problem.textContent = "Please choose a file."; return; }
        const data = await blobToDataURL(file);
        return answer({ button: msg.buttons[0], name: file.name, data: data.slice(data.indexOf(",") + 1) });
      }
      const typed = input.value.trim(), number = Number(typed);
      if (msg.input === "integer" && !/^[+-]?\d+$/.test(typed)) problem.textContent = "Please type a whole number.";
      else if (msg.input === "float" && !/^[+-]?(\d+\.?\d*|\.\d+)$/.test(typed)) problem.textContent = "Please type a number.";
      else if (msg.input !== "text" && msg.min !== null && number < msg.min) problem.textContent = `Please type a number that is ${msg.min} or more.`;
      else if (msg.input !== "text" && msg.max !== null && number > msg.max) problem.textContent = `Please type a number that is ${msg.max} or less.`;
      else return answer({ button: msg.buttons[0], value: msg.input === "text" ? input.value : typed });
      input.focus();
    }

    const buttons = make("div", "buttons", msg.buttons.map((label, i) => {
      const button = make("button", i ? "button second" : "button", [label]);
      button.type = i ? "button" : "submit";
      if (i) button.addEventListener("click", () => answer({ button: label }));
      return button;
    }));
    form.append(buttons);
    form.addEventListener("submit", (e) => { e.preventDefault(); accept(); });
    node.addEventListener("cancel", (e) => { e.preventDefault(); answer({ button: null }); });
    node.append(form);
    document.body.append(node);
    dialogs.set(msg.token, node);
    node.showModal();
    (input || buttons.firstChild).focus();
    if (input && msg.input !== "file") input.select();
  }

  function download(msg) {
    const bytes = Uint8Array.from(atob(msg.data), (c) => c.charCodeAt(0));
    const link = make("a");
    link.download = msg.name;
    link.href = URL.createObjectURL(new Blob([bytes]));
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 10000);
  }

  // ---------- Talking to your program ----------

  function post(path, body) {
    return fetch(CFG.server + path, { method: "POST", headers: { "Content-Type": "text/plain" }, body: JSON.stringify(body) });
  }

  const outbox = [];
  let sending = false;

  function send(item) {
    if (!live) return;
    // Only the newest mouse movement or typing matters if the program is still busy.
    for (let i = outbox.length - 1; item.coalesce && i >= 0 && outbox[i].coalesce; i--) {
      const old = outbox[i];
      if (old.type === item.type && old.target === item.target && old.index === item.index) { outbox.splice(i, 1); break; }
    }
    outbox.push(item);
    pump();
  }

  async function pump() {
    if (sending) return;
    sending = true;
    while (outbox.length) {
      const items = outbox.splice(0);
      try {
        await post("/send", { run: scene.run, items: items });
      } catch (err) { /* The program stopped; the page will say so. */ }
    }
    sending = false;
  }

  function setLive(on) {
    live = on;
    $("offline").hidden = on;
  }

  function connect() {
    if (CFG.server === null || !window.EventSource) { setLive(false); return; }
    const source = new EventSource(CFG.server + "/events");
    source.onopen = () => setLive(true);
    source.onerror = () => {
      setLive(false);
      if (source.readyState === EventSource.CLOSED) setTimeout(connect, 1000);
    };
    source.onmessage = (m) => { for (const msg of JSON.parse(m.data)) handle(msg); };
  }

  // ---------- Events ----------
  // An event happens to a shape, then its canvas, then any frames around it, then the whole app.

  const BUTTON_MASK = { 1: 1, 2: 4, 3: 2 };
  let hover = [], press = null, lastMouse = { clientX: 0, clientY: 0, screenX: 0, screenY: 0 };
  const clicks = { count: 0, time: 0, x: 0, y: 0, num: 0 };
  const held = new Map();   // keys that are down now

  function bindings(id) {
    if (id === APP) return scene.events;
    const board = shapeBoards.get(id);
    if (board) return board.shapes.get(id).events;
    const item = widgets.get(id);
    return item ? item.data.events : [];
  }

  function chainFrom(node) {
    const chain = [];
    if (!node || !node.closest || node.closest("dialog")) return chain;
    const shape = node.closest("[data-id]");
    if (shape) chain.push(Number(shape.dataset.id));
    for (let w = node.closest("[data-widget]"); w; w = w.parentElement.closest("[data-widget]")) chain.push(Number(w.dataset.widget));
    chain.push(APP);
    return chain;
  }

  function pointOn(id, e) {
    if (id === APP) return { x: Math.round(e.clientX), y: Math.round(e.clientY) };
    const board = shapeBoards.get(id) || boards.get(id);
    if (board) {
      const matrix = board.layer.getScreenCTM();
      if (!matrix) return { x: 0, y: 0 };
      const p = new DOMPoint(e.clientX, e.clientY).matrixTransform(matrix.inverse());
      return { x: Math.round(p.x), y: Math.round(p.y) };
    }
    const item = widgets.get(id);
    if (!item) return { x: 0, y: 0 };
    const edge = item.node.getBoundingClientRect();
    return { x: Math.round(e.clientX - edge.left), y: Math.round(e.clientY - edge.top) };
  }

  function modsOk(spec, e) {
    return spec.m.every((m) => ({ Shift: e.shiftKey, Control: e.ctrlKey, Alt: e.altKey, Meta: e.metaKey })[m]);
  }

  function fire(targets, test, mouse, extra, coalesce) {
    let count = 0;
    for (const target of targets) {
      bindings(target).forEach((spec, index) => {
        if (!test(spec)) return;
        const ev = Object.assign(pointOn(target, mouse), { x_root: Math.round(mouse.screenX), y_root: Math.round(mouse.screenY) }, extra);
        send({ type: "event", target, index, event: ev, coalesce });
        count++;
      });
    }
    return count;
  }

  function updateHover(e, node) {
    const chain = chainFrom(node), old = hover;
    hover = chain;
    fire(old.filter((id) => !chain.includes(id)), (s) => s.t === "leave", e);
    fire(chain.filter((id) => !old.includes(id)), (s) => s.t === "enter", e);
  }

  document.addEventListener("pointerdown", (e) => {
    usingMouse = true;
    const chain = chainFrom(e.target);
    if (!chain.length) return;
    const board = e.target.closest(".canvas");
    if (board) board.setPointerCapture(e.pointerId);
    const num = e.button + 1, now = performance.now();
    const again = num === clicks.num && now - clicks.time < 400 && Math.abs(e.clientX - clicks.x) < 5 && Math.abs(e.clientY - clicks.y) < 5;
    Object.assign(clicks, { count: again ? clicks.count + 1 : 1, time: now, x: e.clientX, y: e.clientY, num: num });
    press = chain;
    const buttonOk = (s) => (s.b === 0 || s.b === num) && modsOk(s, e);
    for (const target of chain) {
      // A double click runs the "<Double-Button-1>" handler instead of "<Button-1>" when there is one.
      const list = bindings(target);
      let kind = "down";
      if (clicks.count >= 3 && list.some((s) => s.t === "triple" && buttonOk(s))) kind = "triple";
      else if (clicks.count >= 2 && list.some((s) => s.t === "double" && buttonOk(s))) kind = "double";
      fire([target], (s) => s.t === kind && buttonOk(s), e, { num: num });
    }
  });

  document.addEventListener("pointermove", (e) => {
    lastMouse = { clientX: e.clientX, clientY: e.clientY, screenX: e.screenX, screenY: e.screenY };
    if (!press) updateHover(e, e.target);
    fire(press || hover, (s) => s.t === "move" && (!s.drag || (e.buttons & BUTTON_MASK[s.drag])) && modsOk(s, e), e, {}, true);
  });

  document.addEventListener("pointerup", (e) => {
    if (!press) return;
    const num = e.button + 1;
    fire(press, (s) => s.t === "up" && (s.b === 0 || s.b === num) && modsOk(s, e), e, { num: num });
    press = null;
    updateHover(e, document.elementFromPoint(e.clientX, e.clientY));
  });

  document.addEventListener("pointercancel", () => { press = null; });
  document.documentElement.addEventListener("pointerleave", (e) => { if (!press) updateHover(e, null); });

  document.addEventListener("wheel", (e) => {
    const count = fire(chainFrom(e.target), (s) => s.t === "wheel" && modsOk(s, e), e, { delta: Math.round(-e.deltaY) });
    if (count) e.preventDefault();
  }, { passive: false });

  document.addEventListener("contextmenu", (e) => {
    const listening = (id) => bindings(id).some((s) => s.b === 3 || s.drag === 3);
    if (e.target.closest(".canvas") || chainFrom(e.target).some(listening)) e.preventDefault();
  });

  function keysym(e) {
    if (CFG.keys[e.key]) return CFG.keys[e.key];
    if (["Shift", "Control", "Alt", "Meta"].includes(e.key)) return e.key + (e.code.endsWith("Right") ? "_R" : "_L");
    if (e.key.length === 1) return CFG.chars[e.key] || e.key;
    return e.key;
  }

  function keyChar(e) {
    if (e.key.length === 1) return e.key;
    return { Enter: "\r", Tab: "\t", Backspace: "\b", Escape: "\x1b" }[e.key] || "";
  }

  // Canvases and shapes hear every key, except while someone is typing in a widget.
  function fireKey(kind, key, e, typing) {
    const targets = [];
    if (!typing) {
      for (const [id, board] of boards) {
        for (const [shapeId, s] of board.shapes) if (s.events.some((spec) => spec.t === kind)) targets.push(shapeId);
        targets.push(id);
      }
    }
    for (const id of chainFrom(document.activeElement)) if (id !== APP && !targets.includes(id)) targets.push(id);
    targets.push(APP);
    let count = 0, special = false;
    for (const target of targets) {
      // Like Tkinter, a handler for a specific key wins over a handler for every key.
      const exact = (s) => s.t === kind && s.k === key.keysym && modsOk(s, e);
      const any = (s) => s.t === kind && s.k === null && modsOk(s, e);
      const found = bindings(target).some(exact);
      special = special || found;
      count += fire([target], found ? exact : any, lastMouse, key);
    }
    return { count, special };
  }

  window.addEventListener("keydown", (e) => {
    usingMouse = false;
    if (dialogs.size || e.isComposing || !e.key) return;
    const typing = Boolean(e.target.closest && e.target.closest("input, textarea, select"));
    const key = { char: keyChar(e), keysym: keysym(e), keycode: e.keyCode };
    if (!typing) held.set(e.code, key);
    const { count, special } = fireKey("keydown", key, e, typing);
    const onButton = e.target.closest && e.target.closest("button") && (e.key === "Enter" || e.key === " ");
    if (count && !typing && !onButton && !e.ctrlKey && !e.metaKey && !/^F\d+$/.test(e.key) && (e.key !== "Tab" || special)) e.preventDefault();
  });

  window.addEventListener("keyup", (e) => {
    if (dialogs.size || !e.key) return;
    const key = held.get(e.code), typing = !key && Boolean(e.target.closest && e.target.closest("input, textarea, select"));
    held.delete(e.code);
    fireKey("keyup", key || { char: keyChar(e), keysym: keysym(e), keycode: e.keyCode }, e, typing);
  });

  // If the page stops listening while a key is down, let the program know the key is no longer held.
  function releaseKeys() {
    for (const key of held.values()) fireKey("keyup", key, {}, false);
    held.clear();
  }

  document.addEventListener("focusin", (e) => fire(chainFrom(e.target).filter((id) => id !== APP), (s) => s.t === "focusin", lastMouse));
  document.addEventListener("focusout", (e) => fire(chainFrom(e.target).filter((id) => id !== APP), (s) => s.t === "focusout", lastMouse));
  window.addEventListener("focus", () => fire([...boards.keys(), APP], (s) => s.t === "focusin", lastMouse));
  window.addEventListener("blur", () => { releaseKeys(); fire([...boards.keys(), APP], (s) => s.t === "focusout", lastMouse); });

  // ---------- Saving a canvas as a picture ----------

  function blobToDataURL(blob) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(reader.result);
      reader.onerror = reject;
      reader.readAsDataURL(blob);
    });
  }

  async function fetchDataURL(url) {
    const response = await fetch(url);
    if (!response.ok) throw new Error(response.status);
    return blobToDataURL(await response.blob());
  }

  // A saved picture can only include internet images that are copied into it first.
  async function inlineImage(id, src) {
    if (src.startsWith("data:")) return src;
    try { return await fetchDataURL(src); } catch (err) { /* The site does not share the image with pages. */ }
    if (live) {
      try { return await fetchDataURL(CFG.server + "/image?id=" + id); } catch (err) { /* Python could not get it either. */ }
    }
    return null;
  }

  async function toPNG(s) {
    const images = {};
    const missing = [];
    await Promise.all(Object.keys(scene.images).map(async (id) => {
      if (!s.shapes.some((shape) => shape.kind === "image" && shape.img == id)) return;
      await loadImage(id, scene.images[id]);
      images[id] = await inlineImage(id, scene.images[id]);
      if (!images[id]) missing.push(scene.images[id]);
    }));
    if (missing.length) console.warn("Easy App could not include these images in the saved picture:", missing);
    const svg = el("svg", { width: s.width, height: s.height, viewBox: `0 0 ${s.width} ${s.height}` });
    svg.append(el("rect", { width: s.width, height: s.height, fill: s.color }));
    for (const shape of s.shapes) svg.append(build(shape, images));
    const img = new Image();
    img.src = "data:image/svg+xml;charset=utf-8," + encodeURIComponent(new XMLSerializer().serializeToString(svg));
    await img.decode();
    const canvas = document.createElement("canvas");
    canvas.width = s.width;
    canvas.height = s.height;
    canvas.getContext("2d").drawImage(img, 0, 0);
    return canvas.toDataURL("image/png");
  }

  setScene(DATA.scene);
  connect();
})();
</script>
</body>
</html>
'''


"""
MIT License
Copyright (c) 2026 Joe Mazzone

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
"""
