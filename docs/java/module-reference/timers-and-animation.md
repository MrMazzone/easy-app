# Timers and Animation

Timers run code later, without stopping the rest of your app. Times are in milliseconds: 1000 milliseconds is 1 second.

Timers start when your program reaches `EasyApp.end()`.

## Run Code Over and Over

`EasyApp.every(milliseconds, handler)`

This is how you make animations and games.

```java
public class Main {
    private static EasyApp.Circle ball;
    private static double speed = 5;

    public static void main(String[] args) {
        EasyApp.loadApp();

        new EasyApp.Canvas(600, 300);
        ball = new EasyApp.Circle(50, 150, 25);
        ball.setColor("red");

        EasyApp.every(16, () -> move());

        EasyApp.end();
    }

    private static void move() {
        double x = ball.getCenterX() + speed;
        if (x < 25 || x > 575) {
            speed = -speed;
        }
        ball.setCenter(x, 150);
    }
}
```

{% hint style="info" %}
`EasyApp.every(16, ...)` runs about 60 times a second, which looks smooth.
{% endhint %}

## Run Code Once

`EasyApp.after(milliseconds, handler)`

```java
EasyApp.Label message = new EasyApp.Label("Get ready...");
EasyApp.after(3000, () -> message.setText("GO!"));
```

## Stopping a Timer

Both methods return an `EasyApp.Timer`. Keep it in a variable to stop it later.

| Method        | Description                                     |
| ------------- | ----------------------------------------------- |
| `stop()`      | Used to stop the timer.                         |
| `isRunning()` | true until the timer is stopped or is finished. |

```java
public class Main {
    private static int seconds = 10;
    private static EasyApp.Label clock;
    private static EasyApp.Timer timer;

    public static void main(String[] args) {
        EasyApp.loadApp("Countdown");

        clock = new EasyApp.Label("10");
        clock.setSize(60);
        timer = EasyApp.every(1000, () -> tick());

        EasyApp.end();
    }

    private static void tick() {
        seconds--;
        clock.setText("" + seconds);
        if (seconds == 0) {
            timer.stop();
            EasyApp.showMessage("Time is up!");
        }
    }
}
```

## Holding Down a Key

For a game, let the keys change a speed and let the timer do the moving. The movement is smooth, and two keys can be held at once.

```java
public class Main {
    private static double speed = 0;

    public static void main(String[] args) {
        EasyApp.loadApp();

        EasyApp.Canvas canvas = new EasyApp.Canvas(500, 300, "black");
        EasyApp.RegPolygon ship = new EasyApp.RegPolygon(3, 250, 250, 25);
        ship.setColor("white");
        ship.rotate(-90);      // Point it up

        canvas.eventSetup("<Left>", () -> speed = -6);
        canvas.eventSetup("<Right>", () -> speed = 6);
        canvas.eventSetup("<KeyRelease-Left>", () -> speed = 0);
        canvas.eventSetup("<KeyRelease-Right>", () -> speed = 0);
        EasyApp.every(16, () -> ship.setCenter(ship.getCenterX() + speed, 250));

        EasyApp.end();
    }
}
```

## If a Timer Has an Error

If code run by `every()` has an error, Easy App prints the error in the terminal and stops that timer, so you do not get the same error 60 times a second.
