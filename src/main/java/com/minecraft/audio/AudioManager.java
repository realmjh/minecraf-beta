package com.minecraft.audio;

import org.joml.Vector3f;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALCCapabilities;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.openal.AL10.*;
import static org.lwjgl.openal.ALC10.*;

public class AudioManager {

    private long device;
    private long context;
    private Map<String, Integer> soundBuffers;
    private Map<String, Integer> soundSources;

    public AudioManager() {
        soundBuffers = new HashMap<>();
        soundSources = new HashMap<>();
    }

    public void init() {
        // Initialize OpenAL
        String defaultDeviceName = alcGetString(0, ALC_DEFAULT_DEVICE_SPECIFIER);
        device = alcOpenDevice(defaultDeviceName);

        if (device == 0) {
            throw new IllegalStateException("Failed to open OpenAL device");
        }

        ALCCapabilities deviceCaps = ALC.createCapabilities(device);
        context = alcCreateContext(device, (IntBuffer) null);

        if (context == 0) {
            throw new IllegalStateException("Failed to create OpenAL context");
        }

        alcMakeContextCurrent(context);
        AL.createCapabilities(deviceCaps);

        // Set listener properties
        alListener3f(AL_POSITION, 0, 0, 0);
        alListener3f(AL_VELOCITY, 0, 0, 0);
        alListener3f(AL_ORIENTATION, 0, 0, -1);

        // Load sound effects
        loadSounds();
    }

    private void loadSounds() {
        // For now, create placeholder sound buffers
        // In a real implementation, these would load actual sound files

        // Block sounds
        createPlaceholderSound("block.break");
        createPlaceholderSound("block.place");
        createPlaceholderSound("block.stone.break");
        createPlaceholderSound("block.wood.break");
        createPlaceholderSound("block.grass.break");

        // Player sounds
        createPlaceholderSound("player.hurt");
        createPlaceholderSound("player.die");
        createPlaceholderSound("player.levelup");

        // Item sounds
        createPlaceholderSound("item.pickup");
        createPlaceholderSound("item.drop");

        // Entity sounds
        createPlaceholderSound("entity.zombie.ambient");
        createPlaceholderSound("entity.zombie.hurt");
        createPlaceholderSound("entity.skeleton.ambient");
        createPlaceholderSound("entity.creeper.hiss");
        createPlaceholderSound("entity.explosion");

        // Ambient sounds
        createPlaceholderSound("ambient.cave");
        createPlaceholderSound("ambient.water");
        createPlaceholderSound("ambient.lava");

        // UI sounds
        createPlaceholderSound("ui.button.click");
        createPlaceholderSound("ui.craft");
    }

    private void createPlaceholderSound(String name) {
        // Create a simple sine wave as placeholder
        int sampleRate = 44100;
        int duration = 1; // 1 second
        int numSamples = sampleRate * duration;
        ByteBuffer buffer = ByteBuffer.allocateDirect(numSamples * 2); // 16-bit samples

        // Generate sine wave
        double frequency = 440.0; // A4 note
        for (int i = 0; i < numSamples; i++) {
            double angle = 2.0 * Math.PI * frequency * i / sampleRate;
            short sample = (short) (Math.sin(angle) * 32767 * 0.1); // Low volume
            buffer.putShort(sample);
        }
        buffer.flip();

        // Create OpenAL buffer
        int bufferId = alGenBuffers();
        alBufferData(bufferId, AL_FORMAT_MONO16, buffer, sampleRate);
        soundBuffers.put(name, bufferId);

        // Create source
        int sourceId = alGenSources();
        alSourcei(sourceId, AL_BUFFER, bufferId);
        alSourcef(sourceId, AL_GAIN, 0.5f);
        soundSources.put(name, sourceId);
    }

    public void playSound(String soundName, Vector3f position, float volume, float pitch) {
        Integer sourceId = soundSources.get(soundName);
        if (sourceId != null) {
            alSource3f(sourceId, AL_POSITION, position.x, position.y, position.z);
            alSourcef(sourceId, AL_GAIN, volume);
            alSourcef(sourceId, AL_PITCH, pitch);
            alSourcePlay(sourceId);
        }
    }

    public void playSound(String soundName) {
        playSound(soundName, new Vector3f(0, 0, 0), 1.0f, 1.0f);
    }

    public void play2DSound(String soundName, float volume) {
        Integer sourceId = soundSources.get(soundName);
        if (sourceId != null) {
            alSourcei(sourceId, AL_SOURCE_RELATIVE, AL_TRUE);
            alSource3f(sourceId, AL_POSITION, 0, 0, 0);
            alSourcef(sourceId, AL_GAIN, volume);
            alSourcePlay(sourceId);
        }
    }

    public void updateListenerPosition(Vector3f position, Vector3f rotation) {
        alListener3f(AL_POSITION, position.x, position.y, position.z);

        // Calculate orientation vectors from rotation
        float yaw = (float) Math.toRadians(rotation.y);
        float pitch = (float) Math.toRadians(rotation.x);

        float lookX = (float) (Math.sin(yaw) * Math.cos(pitch));
        float lookY = (float) -Math.sin(pitch);
        float lookZ = (float) (-Math.cos(yaw) * Math.cos(pitch));

        float[] orientation = {
            lookX, lookY, lookZ,  // "at" vector
            0, 1, 0               // "up" vector
        };

        alListenerfv(AL_ORIENTATION, orientation);
    }

    public void stopSound(String soundName) {
        Integer sourceId = soundSources.get(soundName);
        if (sourceId != null) {
            alSourceStop(sourceId);
        }
    }

    public void stopAllSounds() {
        for (Integer sourceId : soundSources.values()) {
            alSourceStop(sourceId);
        }
    }

    public void cleanup() {
        // Delete sources
        for (Integer sourceId : soundSources.values()) {
            alDeleteSources(sourceId);
        }
        soundSources.clear();

        // Delete buffers
        for (Integer bufferId : soundBuffers.values()) {
            alDeleteBuffers(bufferId);
        }
        soundBuffers.clear();

        // Destroy context and close device
        alcDestroyContext(context);
        alcCloseDevice(device);
    }
}