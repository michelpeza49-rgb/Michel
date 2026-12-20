package com.example.game.engine

import android.opengl.GLES20
import android.util.Log

class WorldShaderProgram {
    val programId: Int

    val aPosLoc: Int
    val aNormalLoc: Int
    val aColorLoc: Int

    val uMvpMatrixLoc: Int
    val uModelMatrixLoc: Int
    val uSunDirLoc: Int
    val uSunColorLoc: Int
    val uSkyColorLoc: Int
    val uGroundColorLoc: Int
    val uFogColorLoc: Int
    val uFogDensityLoc: Int
    val uCameraPosLoc: Int
    val uLightPosLoc: Int
    val uLightColorLoc: Int
    val uActiveLightsLoc: Int
    val uEmissiveBoostLoc: Int
    val uColorTintLoc: Int

    init {
        programId = ShaderUtils.linkProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosLoc = GLES20.glGetAttribLocation(programId, "aPos")
        aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
        aColorLoc = GLES20.glGetAttribLocation(programId, "aColor")

        uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrixLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uSunDirLoc = GLES20.glGetUniformLocation(programId, "uSunDir")
        uSunColorLoc = GLES20.glGetUniformLocation(programId, "uSunColor")
        uSkyColorLoc = GLES20.glGetUniformLocation(programId, "uSkyColor")
        uGroundColorLoc = GLES20.glGetUniformLocation(programId, "uGroundColor")
        uFogColorLoc = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensityLoc = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uCameraPosLoc = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uLightPosLoc = GLES20.glGetUniformLocation(programId, "uLightPos")
        uLightColorLoc = GLES20.glGetUniformLocation(programId, "uLightColor")
        uActiveLightsLoc = GLES20.glGetUniformLocation(programId, "uActiveLights")
        uEmissiveBoostLoc = GLES20.glGetUniformLocation(programId, "uEmissiveBoost")
        uColorTintLoc = GLES20.glGetUniformLocation(programId, "uColorTint")
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;

            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;

            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec3 vColor;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
                vColor = aColor;
                gl_Position = uMvpMatrix * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;

            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyColor;
            uniform vec3 uGroundColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCameraPos;
            uniform vec3 uLightPos[4];
            uniform vec3 uLightColor[4];
            uniform int uActiveLights;
            uniform float uEmissiveBoost;
            uniform vec3 uColorTint;

            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec3 vColor;

            void main() {
                vec3 N = normalize(vWorldNormal);
                vec3 L = normalize(uSunDir);
                vec3 V = normalize(uCameraPos - vWorldPos);

                // Hemisphere ambient
                float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = mix(uGroundColor, uSkyColor, hemi) * 0.58;

                // Directional sun diffuse + Blinn-Phong specular
                float NdotL = max(dot(N, L), 0.0);
                vec3 diffuse = uSunColor * NdotL * 0.85;
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), 28.0) * 0.24;
                vec3 specular = uSunColor * spec * NdotL;

                // Dynamic point lights (muzzle flash, explosions, beacons)
                vec3 dynamicLight = vec3(0.0);
                for (int i = 0; i < 4; i++) {
                    if (i >= uActiveLights) break;
                    vec3 toLight = uLightPos[i] - vWorldPos;
                    float distSq = dot(toLight, toLight) + 0.6;
                    float atten = clamp(1.0 / (1.0 + distSq * 0.045), 0.0, 1.0);
                    float ld = max(dot(N, normalize(toLight)), 0.15);
                    dynamicLight += uLightColor[i] * ld * atten;
                }

                vec3 baseColor = vColor * uColorTint;
                vec3 litColor = baseColor * (ambient + diffuse + dynamicLight) + specular;
                litColor += baseColor * uEmissiveBoost;

                // Subtle rim light for modern 3D silhouette clarity
                float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * 0.14;
                litColor += uSkyColor * rim;

                // Exponential squared distance fog
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 1.6));
                fogFactor = clamp(fogFactor, 0.0, 0.92);
                vec3 finalColor = mix(litColor, uFogColor, fogFactor);

                gl_FragColor = vec4(finalColor, 1.0);
            }
        """
    }
}

class ParticleShaderProgram {
    val programId: Int
    val aPosLoc: Int
    val aColorLoc: Int
    val uMvpMatrixLoc: Int

    init {
        programId = ShaderUtils.linkProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosLoc = GLES20.glGetAttribLocation(programId, "aPos")
        aColorLoc = GLES20.glGetAttribLocation(programId, "aColor")
        uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec3 aPos;
            attribute vec4 aColor;
            varying vec4 vColor;

            void main() {
                vColor = aColor;
                gl_Position = uMvpMatrix * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec4 vColor;

            void main() {
                gl_FragColor = vColor;
            }
        """
    }
}

object ShaderUtils {
    private const val TAG = "ShaderUtils"

    fun linkProgram(vertexSource: String, fragmentSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e(TAG, "Program link error: ${GLES20.glGetProgramInfoLog(program)}")
            GLES20.glDeleteProgram(program)
        }
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e(TAG, "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
        }
        return shader
    }
}
