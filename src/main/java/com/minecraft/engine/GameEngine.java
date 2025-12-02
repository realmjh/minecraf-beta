package com.minecraft.engine;

public class GameEngine implements Runnable {

    private final Window window;
    private final Timer timer;
    private final IGameLogic gameLogic;
    private final int targetFps;
    private final int targetUps;

    // FPS tracking
    private int fps = 0;
    private int frameCount = 0;
    private double lastFpsTime = 0;

    public GameEngine(String windowTitle, int width, int height, int targetFps, int targetUps, IGameLogic gameLogic) {
        this.targetFps = targetFps;
        this.targetUps = targetUps;
        this.gameLogic = gameLogic;
        window = new Window(windowTitle, width, height);
        timer = new Timer();
    }

    public void start() {
        String osName = System.getProperty("os.name");
        if (osName.contains("Mac")) {
            // macOS requires this to run on the main thread
            run();
        } else {
            Thread gameLoopThread = new Thread(this, "GAME_LOOP_THREAD");
            gameLoopThread.start();
        }
    }

    @Override
    public void run() {
        try {
            init();
            gameLoop();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            cleanup();
        }
    }

    protected void init() throws Exception {
        window.init();
        timer.init();
        gameLogic.init(window);
    }

    protected void gameLoop() {
        float elapsedTime;
        float accumulator = 0f;
        float interval = 1f / targetUps;

        boolean running = true;
        lastFpsTime = timer.getTime();

        while (running && !window.shouldClose()) {
            elapsedTime = timer.getElapsedTime();
            accumulator += elapsedTime;

            input();

            while (accumulator >= interval) {
                update(interval);
                accumulator -= interval;
            }

            render();

            // Update FPS counter
            updateFPS();

            if (!window.isvSync()) {
                sync();
            }
        }
    }

    private void updateFPS() {
        frameCount++;
        double currentTime = timer.getTime();
        if (currentTime - lastFpsTime >= 1.0) {
            fps = frameCount;
            frameCount = 0;
            lastFpsTime = currentTime;
        }
    }

    public int getFPS() {
        return fps;
    }

    private void sync() {
        float loopSlot = 1f / targetFps;
        double endTime = timer.getLastLoopTime() + loopSlot;
        while (timer.getTime() < endTime) {
            try {
                Thread.sleep(1);
            } catch (InterruptedException ie) {
                // Ignore
            }
        }
    }

    protected void input() {
        gameLogic.input(window);
    }

    protected void update(float interval) {
        gameLogic.update(interval);
    }

    protected void render() {
        gameLogic.render(window);
        window.update();
    }

    protected void cleanup() {
        gameLogic.cleanup();
        window.cleanup();
    }
}