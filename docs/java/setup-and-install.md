# Setup and Install

The Java version of Easy App is a single file, `EasyApp.java`, which can be found and downloaded from GitHub. Use the **Download raw file** button on this page:

{% embed url="https://github.com/MrMazzone/easy-app/blob/main/EasyApp.java" %}

## Easy App File

Once you have the `EasyApp.java` file, put it in the same folder as your program (for example, next to `Main.java`).

```
my-project/
├── EasyApp.java
└── Main.java
```

## Requirements

* **Java 17 or newer.** Check your version with `java -version`.
* **A web browser.** Easy App shows your app in your web browser.

Easy App only uses the Java standard library, so there is nothing else to install.

## Compiling and Running

Compile both files and run your program from the folder they are in:

```
javac *.java
java Main
```

When your program runs, Easy App opens your app in your web browser at <http://localhost:8800/>.

{% hint style="info" %}
Most editors compile every `.java` file in the folder for you, so pressing Run works as long as `EasyApp.java` is in the same folder as your program.
{% endhint %}

See the [Starter Template](starter-template.md) to write your first program.
