// Paddle Ball
// Shows: a game with a timer, keys that can be held down, a score, and a restart button.

public class PaddleBall {
    private EasyApp.Label scoreboard;
    private EasyApp.Rectangle paddle;
    private EasyApp.Circle ball;
    private EasyApp.Text message;
    private EasyApp.Button startButton;

    private boolean playing = false;
    private int score = 0;
    private double paddleSpeed = 0;
    private double ballDx = 4;
    private double ballDy = 4;

    public static void main(String[] args) {
        EasyApp.loadApp("Paddle Ball", "midnight blue");
        new PaddleBall();
        EasyApp.end();
    }

    public PaddleBall() {
        scoreboard = new EasyApp.Label("Score: 0");
        scoreboard.setSize(20);
        scoreboard.setBold(true);

        EasyApp.Canvas canvas = new EasyApp.Canvas(700, 450, "black");

        paddle = new EasyApp.Rectangle(300, 420, 100, 14);
        paddle.setColor("white");
        ball = new EasyApp.Circle(350, 100, 12);
        ball.setColor("orange");
        message = new EasyApp.Text(350, 220, "Press Start, then use the arrow keys");
        message.setColor("white");
        message.setSize(18);

        startButton = new EasyApp.Button("Start", () -> start());

        canvas.eventSetup("<Left>", () -> paddleSpeed = -9);
        canvas.eventSetup("<Right>", () -> paddleSpeed = 9);
        canvas.eventSetup("<KeyRelease-Left>", () -> paddleSpeed = 0);
        canvas.eventSetup("<KeyRelease-Right>", () -> paddleSpeed = 0);

        EasyApp.every(16, () -> play());
    }

    private void start() {
        playing = true;
        score = 0;
        ballDx = Math.random() < 0.5 ? -4 : 4;
        ballDy = 4;
        ball.setCenter(100 + Math.random() * 500, 60);
        scoreboard.setText("Score: 0");
        message.setVisible(false);
        startButton.setEnabled(false);
    }

    private void gameOver() {
        playing = false;
        message.setText("Game Over");
        message.setVisible(true);
        startButton.setEnabled(true);
    }

    /** Moves everything a little bit. A timer runs this about 60 times a second. */
    private void play() {
        if (!playing) {
            return;
        }

        // Move the paddle, but keep it on the canvas.
        paddle.setX(Math.max(0, Math.min(600, paddle.getX() + paddleSpeed)));

        // Move the ball and bounce it off the walls.
        double x = ball.getCenterX() + ballDx;
        double y = ball.getCenterY() + ballDy;
        if (x < 12 || x > 688) {
            ballDx = -ballDx;
        }
        if (y < 12) {
            ballDy = -ballDy;
        }

        // Did the paddle hit the ball?
        if (ballDy > 0 && y >= 408 && y <= 425 && x >= paddle.getX() - 8 && x <= paddle.getX() + 108) {
            ballDy = -ballDy * 1.05;
            score++;
            scoreboard.setText("Score: " + score);
        }

        ball.setCenter(x, y);
        if (y > 470) {
            gameOver();
        }
    }
}
