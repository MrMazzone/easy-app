"""
Copies page.html into easy_app.py and EasyApp.java.

Both versions show the same web page.  Edit page.html, then run:  python3 page/sync_page.py
Use --check to only see if the copies are up to date.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
PAGE = (ROOT / "page" / "page.html").read_text(encoding="utf-8")


def python_copy(page):
    if "'''" in page:
        raise SystemExit("page.html cannot contain ''' because Python uses it to end the page.")
    return page


def java_copy(page):
    return page.replace("\\", "\\\\").replace('"""', '\\"""')


COPIES = {
    "easy_app.py": (r"(_HTML_TEMPLATE = r''').*?(''')", python_copy),
    "EasyApp.java": (r'(HTML_TEMPLATE = """\n).*?((?<!\\)""";)', java_copy),
}

old = False
for name, (pattern, convert) in COPIES.items():
    path = ROOT / name
    if not path.exists():
        continue
    source = path.read_text(encoding="utf-8")
    synced, count = re.subn(pattern, lambda match: match[1] + convert(PAGE) + match[2], source, flags=re.DOTALL)
    if count != 1:
        raise SystemExit("Could not find the page inside " + name)
    if synced == source:
        print(name + " is up to date")
    elif "--check" in sys.argv:
        print(name + " is OUT OF DATE")
        old = True
    else:
        path.write_text(synced, encoding="utf-8")
        print(name + " updated")
sys.exit(1 if old else 0)
