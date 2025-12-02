package com.minecraft.render;

import com.minecraft.world.Chunk;
import com.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class Frustum {

    private final Vector4f[] planes = new Vector4f[6];

    public Frustum(Matrix4f projectionMatrix, Matrix4f viewMatrix) {
        Matrix4f mvp = new Matrix4f();
        projectionMatrix.mul(viewMatrix, mvp);

        // Extract frustum planes
        for (int i = 0; i < 6; i++) {
            planes[i] = new Vector4f();
        }

        // Left plane
        planes[0].set(
            mvp.m30() + mvp.m00(),
            mvp.m31() + mvp.m01(),
            mvp.m32() + mvp.m02(),
            mvp.m33() + mvp.m03()
        );

        // Right plane
        planes[1].set(
            mvp.m30() - mvp.m00(),
            mvp.m31() - mvp.m01(),
            mvp.m32() - mvp.m02(),
            mvp.m33() - mvp.m03()
        );

        // Bottom plane
        planes[2].set(
            mvp.m30() + mvp.m10(),
            mvp.m31() + mvp.m11(),
            mvp.m32() + mvp.m12(),
            mvp.m33() + mvp.m13()
        );

        // Top plane
        planes[3].set(
            mvp.m30() - mvp.m10(),
            mvp.m31() - mvp.m11(),
            mvp.m32() - mvp.m12(),
            mvp.m33() - mvp.m13()
        );

        // Near plane
        planes[4].set(
            mvp.m30() + mvp.m20(),
            mvp.m31() + mvp.m21(),
            mvp.m32() + mvp.m22(),
            mvp.m33() + mvp.m23()
        );

        // Far plane
        planes[5].set(
            mvp.m30() - mvp.m20(),
            mvp.m31() - mvp.m21(),
            mvp.m32() - mvp.m22(),
            mvp.m33() - mvp.m23()
        );

        // Normalize planes
        for (Vector4f plane : planes) {
            float length = (float) Math.sqrt(plane.x * plane.x + plane.y * plane.y + plane.z * plane.z);
            plane.div(length);
        }
    }

    public boolean isChunkInFrustum(Chunk chunk) {
        // Optimized frustum culling - only render chunks visible in the camera frustum
        // This significantly improves performance by skipping chunks behind the camera
        // or outside the field of view

        // Add a buffer zone to prevent chunks from unloading too aggressively when turning camera
        float buffer = 8.0f; // Expand bounding box by 8 blocks in all directions

        float minX = chunk.getWorldX() - buffer;
        float minY = -buffer;
        float minZ = chunk.getWorldZ() - buffer;
        float maxX = minX + World.CHUNK_SIZE + (buffer * 2);
        float maxY = World.WORLD_HEIGHT + buffer;
        float maxZ = minZ + World.CHUNK_SIZE + (buffer * 2);

        // Check all 8 corners of the chunk bounding box against each frustum plane
        for (Vector4f plane : planes) {
            // Count how many corners are outside this plane
            int outside = 0;

            // Test all 8 corners
            if (plane.x * minX + plane.y * minY + plane.z * minZ + plane.w < 0) outside++;
            if (plane.x * maxX + plane.y * minY + plane.z * minZ + plane.w < 0) outside++;
            if (plane.x * minX + plane.y * maxY + plane.z * minZ + plane.w < 0) outside++;
            if (plane.x * maxX + plane.y * maxY + plane.z * minZ + plane.w < 0) outside++;
            if (plane.x * minX + plane.y * minY + plane.z * maxZ + plane.w < 0) outside++;
            if (plane.x * maxX + plane.y * minY + plane.z * maxZ + plane.w < 0) outside++;
            if (plane.x * minX + plane.y * maxY + plane.z * maxZ + plane.w < 0) outside++;
            if (plane.x * maxX + plane.y * maxY + plane.z * maxZ + plane.w < 0) outside++;

            // If all 8 corners are outside this plane, the chunk is not visible
            if (outside == 8) {
                return false;
            }
        }

        return true;
    }
}