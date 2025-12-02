package com.minecraft.render;

import com.minecraft.entity.Player;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class Camera {

    private Vector3f position;
    private Vector3f rotation;
    private Matrix4f viewMatrix;

    // Camera modes
    public enum Mode {
        FIRST_PERSON,
        THIRD_PERSON_BACK,
        THIRD_PERSON_FRONT
    }

    private Mode mode = Mode.FIRST_PERSON;
    private float thirdPersonDistance = 4.0f;

    public Camera() {
        position = new Vector3f();
        rotation = new Vector3f();
        viewMatrix = new Matrix4f();
    }

    public void updateFromPlayer(Player player) {
        Vector3f playerPos = player.getPosition();
        Vector3f playerRot = player.getRotation();

        switch (mode) {
            case FIRST_PERSON:
                // Position at player's eye level
                position.set(playerPos.x, playerPos.y + player.getHeight() * 0.85f, playerPos.z);
                rotation.set(playerRot);
                break;

            case THIRD_PERSON_BACK:
                // Position behind player
                float yaw = (float) Math.toRadians(playerRot.y);
                float pitch = (float) Math.toRadians(playerRot.x);

                float horizontalDist = (float) (thirdPersonDistance * Math.cos(pitch));
                float verticalDist = (float) (thirdPersonDistance * Math.sin(pitch));

                position.x = playerPos.x - (float) (horizontalDist * Math.sin(yaw));
                position.y = playerPos.y + player.getHeight() * 0.85f + verticalDist;
                position.z = playerPos.z + (float) (horizontalDist * Math.cos(yaw));
                rotation.set(playerRot);
                break;

            case THIRD_PERSON_FRONT:
                // Position in front of player
                yaw = (float) Math.toRadians(playerRot.y + 180);
                pitch = (float) Math.toRadians(playerRot.x);

                horizontalDist = (float) (thirdPersonDistance * Math.cos(pitch));
                verticalDist = (float) (thirdPersonDistance * Math.sin(pitch));

                position.x = playerPos.x - (float) (horizontalDist * Math.sin(yaw));
                position.y = playerPos.y + player.getHeight() * 0.85f + verticalDist;
                position.z = playerPos.z + (float) (horizontalDist * Math.cos(yaw));

                // Look at player
                rotation.set(playerRot.x, playerRot.y + 180, playerRot.z);
                break;
        }

        updateViewMatrix();
    }

    private void updateViewMatrix() {
        viewMatrix.identity();

        // Rotation
        viewMatrix.rotate((float) Math.toRadians(rotation.x), new Vector3f(1, 0, 0));
        viewMatrix.rotate((float) Math.toRadians(rotation.y), new Vector3f(0, 1, 0));

        // Translation
        viewMatrix.translate(-position.x, -position.y, -position.z);
    }

    public Matrix4f getViewMatrix() {
        return viewMatrix;
    }

    public Vector3f getPosition() {
        return position;
    }

    public Vector3f getRotation() {
        return rotation;
    }

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public void cycleMode() {
        Mode[] modes = Mode.values();
        int currentIndex = mode.ordinal();
        int nextIndex = (currentIndex + 1) % modes.length;
        mode = modes[nextIndex];
    }

    public float getThirdPersonDistance() {
        return thirdPersonDistance;
    }

    public void setThirdPersonDistance(float distance) {
        this.thirdPersonDistance = distance;
    }
}