package com.minecraft;

import java.io.*;
import java.util.Properties;

public class GameSettings {
    private static final String SETTINGS_FILE = "settings.properties";

    private int renderDistance = 8; // chunks
    private int fov = 70; // degrees
    private boolean vsyncEnabled = true;
    private float mouseSensitivity = 0.5f;
    private float soundVolume = 1.0f;
    private float musicVolume = 0.3f;

    public GameSettings() {
        load();
    }

    public void load() {
        File file = new File(SETTINGS_FILE);
        if (file.exists()) {
            try (InputStream input = new FileInputStream(file)) {
                Properties props = new Properties();
                props.load(input);

                renderDistance = Integer.parseInt(props.getProperty("renderDistance", "8"));
                fov = Integer.parseInt(props.getProperty("fov", "70"));
                vsyncEnabled = Boolean.parseBoolean(props.getProperty("vsync", "true"));
                mouseSensitivity = Float.parseFloat(props.getProperty("mouseSensitivity", "0.5"));
                soundVolume = Float.parseFloat(props.getProperty("soundVolume", "1.0"));
                musicVolume = Float.parseFloat(props.getProperty("musicVolume", "0.3"));

            } catch (IOException | NumberFormatException e) {
                System.err.println("Failed to load settings: " + e.getMessage());
                // Use defaults
            }
        }
    }

    public void save() {
        try (OutputStream output = new FileOutputStream(SETTINGS_FILE)) {
            Properties props = new Properties();

            props.setProperty("renderDistance", String.valueOf(renderDistance));
            props.setProperty("fov", String.valueOf(fov));
            props.setProperty("vsync", String.valueOf(vsyncEnabled));
            props.setProperty("mouseSensitivity", String.valueOf(mouseSensitivity));
            props.setProperty("soundVolume", String.valueOf(soundVolume));
            props.setProperty("musicVolume", String.valueOf(musicVolume));

            props.store(output, "Minecraft Settings");

        } catch (IOException e) {
            System.err.println("Failed to save settings: " + e.getMessage());
        }
    }

    // Getters and setters
    public int getRenderDistance() {
        return renderDistance;
    }

    public void setRenderDistance(int renderDistance) {
        this.renderDistance = Math.max(2, Math.min(16, renderDistance));
    }

    public int getFov() {
        return fov;
    }

    public void setFov(int fov) {
        this.fov = Math.max(30, Math.min(110, fov));
    }

    public boolean isVsyncEnabled() {
        return vsyncEnabled;
    }

    public void setVsyncEnabled(boolean vsyncEnabled) {
        this.vsyncEnabled = vsyncEnabled;
    }

    public float getMouseSensitivity() {
        return mouseSensitivity;
    }

    public void setMouseSensitivity(float mouseSensitivity) {
        this.mouseSensitivity = Math.max(0.1f, Math.min(1.0f, mouseSensitivity));
    }

    public float getSoundVolume() {
        return soundVolume;
    }

    public void setSoundVolume(float soundVolume) {
        this.soundVolume = Math.max(0.0f, Math.min(1.0f, soundVolume));
    }

    public float getMusicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(float musicVolume) {
        this.musicVolume = Math.max(0.0f, Math.min(1.0f, musicVolume));
    }
}