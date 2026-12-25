package com.byZincn.fg26.a_system.renders.spc_renders;

import com.byZincn.fg26.a_system.loaders.img_rel.ImageLoader;
import com.byZincn.fg26.a_system.renders.RenderModule;
import com.byZincn.fg26.s_system.functional_unit.reception.Button;
import com.byZincn.fg26.s_system.scenes.SceneManager;
import org.lwjgl.BufferUtils;
import java.nio.FloatBuffer;
import static org.lwjgl.opengl.GL33.*;

public class ButtonRender implements RenderModule {

    private int vao;
    private int vbo;
    private int shaderProgram;
    private int textureUniform;

    private static final String VERTEX_SHADER = """
            #version 330 core
            
            layout (location = 0) in vec2 aPos;
            layout (location = 1) in vec2 aTexCoord;
            
            out vec2 TexCoord;
            
            void main() {
                gl_Position = vec4(aPos, 0.0, 1.0);
                TexCoord = aTexCoord;
            }
            """;

    private static final String FRAGMENT_SHADER = """
            #version 330 core
            
            in vec2 TexCoord;
            out vec4 FragColor;
            
            uniform sampler2D buttonTexture;
            
            void main() {
                FragColor = texture(buttonTexture, TexCoord);
            }
            """;

    @Override
    public void init() {
        shaderProgram = createShaderProgram();

        vao = glGenVertexArrays();
        vbo = glGenBuffers();

        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);

        // 一个顶点包含：x、y、u、v
        // 四个顶点，每个顶点四个 float
        glBufferData(
                GL_ARRAY_BUFFER,
                4 * 4 * Float.BYTES,
                GL_DYNAMIC_DRAW
        );

        // 顶点位置
        glVertexAttribPointer(
                0, 2, GL_FLOAT, false,
                4 * Float.BYTES, 0L
        );
        glEnableVertexAttribArray(0);

        // 纹理坐标
        glVertexAttribPointer(
                1, 2, GL_FLOAT, false,
                4 * Float.BYTES, 2L * Float.BYTES
        );
        glEnableVertexAttribArray(1);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);

        textureUniform = glGetUniformLocation(
                shaderProgram,
                "buttonTexture"
        );

        // 让 PNG 的透明区域正常显示
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
    }

    @Override
    public void render() {
        if (SceneManager.currentScene == null) {
            return;
        }

        glUseProgram(shaderProgram);
        glUniform1i(textureUniform, 0);

        glActiveTexture(GL_TEXTURE0);
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);

        for (Button button : SceneManager.currentScene.getButtons()) {

            if (!button.visible || button.src == null) {
                continue;
            }

            ImageLoader.Texture texture =
                    ImageLoader.getTexture(button.src);

            if (texture == null) {
                continue;
            }

            // 相对坐标转换为 OpenGL NDC 坐标
            float centerX = (float) (button.relX * 2.0 - 1.0);
            float centerY = (float) (1.0 - button.relY * 2.0);

            float halfWidth = (float) button.width;
            float halfHeight = (float) button.height;

            float left = centerX - halfWidth;
            float right = centerX + halfWidth;
            float top = centerY + halfHeight;
            float bottom = centerY - halfHeight;

            float[] vertices = {
                    // x       y        u     v
                    left, bottom, 0.0f, 1.0f,
                    right, bottom, 1.0f, 1.0f,
                    left, top, 0.0f, 0.0f,
                    right, top, 1.0f, 0.0f
            };

            FloatBuffer buffer = BufferUtils.createFloatBuffer(
                    vertices.length
            );
            buffer.put(vertices).flip();

            glBufferSubData(GL_ARRAY_BUFFER, 0L, buffer);

            glBindTexture(GL_TEXTURE_2D, texture.id());

            glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        }

        glBindTexture(GL_TEXTURE_2D, 0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);
        glUseProgram(0);
    }

    @Override
    public void cleanup() {
        glDeleteBuffers(vbo);
        glDeleteVertexArrays(vao);
        glDeleteProgram(shaderProgram);
    }

    private int createShaderProgram() {
        int vertexShader = compileShader(
                GL_VERTEX_SHADER,
                VERTEX_SHADER
        );

        int fragmentShader = compileShader(
                GL_FRAGMENT_SHADER,
                FRAGMENT_SHADER
        );

        int program = glCreateProgram();

        glAttachShader(program, vertexShader);
        glAttachShader(program, fragmentShader);
        glLinkProgram(program);

        if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE) {
            String log = glGetProgramInfoLog(program);
            throw new IllegalStateException(
                    "Shader linking failed:\n" + log
            );
        }

        glDeleteShader(vertexShader);
        glDeleteShader(fragmentShader);

        return program;
    }

    private int compileShader(int type, String source) {
        int shader = glCreateShader(type);

        glShaderSource(shader, source);
        glCompileShader(shader);

        if (glGetShaderi(shader, GL_COMPILE_STATUS) == GL_FALSE) {
            String log = glGetShaderInfoLog(shader);
            throw new IllegalStateException(
                    "Shader compilation failed:\n" + log
            );
        }

        return shader;
    }
}