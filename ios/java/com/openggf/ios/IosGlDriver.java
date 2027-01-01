package com.openggf.ios;

import com.openggf.platform.gl.GlDriver;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;

import org.graalvm.nativeimage.c.type.CTypeConversion;
import org.graalvm.word.WordFactory;

import static com.openggf.ios.IosNative.address;

/** OpenGL ES 3.0 on iOS (OpenGLES.framework) for the engine. Every call is on the engine thread. */
final class IosGlDriver implements GlDriver {
    private static final int GL_COLOR_WRITEMASK = 0x0C23;
    private static final int GL_INFO_LOG_LENGTH = 0x8B84;
    private final Object identity = new Object();
    private ByteBuffer scratch = ByteBuffer.allocateDirect(64 * 1024).order(ByteOrder.nativeOrder());

    private static int b(boolean value) { return value ? 1 : 0; }

    private ByteBuffer scratch(int bytes) {
        if (scratch.capacity() < bytes) {
            scratch = ByteBuffer.allocateDirect(Math.max(bytes, scratch.capacity() * 2)).order(ByteOrder.nativeOrder());
        }
        scratch.clear();
        return scratch;
    }

    /** NUL-terminated UTF-8 copy in the scratch buffer. */
    private long cString(CharSequence text) {
        byte[] bytes = text.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer buffer = scratch(bytes.length + 1);
        buffer.put(bytes).put((byte) 0);
        return address(buffer.clear());
    }

    private String readString(int length) {
        byte[] bytes = new byte[Math.max(0, length)];
        scratch.get(0, bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static long bytes(java.nio.Buffer buffer, int elementBytes) {
        return buffer == null ? 0 : (long) buffer.remaining() * elementBytes;
    }

    @Override public Object contextIdentity() { return identity; }
    @Override public boolean isEmbedded() { return true; }
    @Override public boolean supportsPixelUnpackOffsets() { return false; }

    @Override public void glActiveTexture(int texture) { IosGl.glActiveTexture(texture); }
    @Override public void glAttachShader(int program, int shader) { IosGl.glAttachShader(program, shader); }
    @Override public void glBindAttribLocation(int program, int index, CharSequence name) { IosGl.glBindAttribLocation(program, index, cString(name)); }
    @Override public void glBindBuffer(int target, int buffer) { IosGl.glBindBuffer(target, buffer); }
    @Override public void glBindFramebuffer(int target, int framebuffer) { IosGl.glBindFramebuffer(target, framebuffer); }
    @Override public void glBindRenderbuffer(int target, int renderbuffer) { IosGl.glBindRenderbuffer(target, renderbuffer); }
    @Override public void glBindSampler(int unit, int sampler) { IosGl.glBindSampler(unit, sampler); }
    @Override public void glBindTexture(int target, int texture) { IosGl.glBindTexture(target, texture); }
    @Override public void glBindVertexArray(int array) { IosGl.glBindVertexArray(array); }
    @Override public void glBlendEquation(int mode) { IosGl.glBlendEquation(mode); }
    @Override public void glBlendEquationSeparate(int modeRGB, int modeAlpha) { IosGl.glBlendEquationSeparate(modeRGB, modeAlpha); }
    @Override public void glBlendFunc(int sfactor, int dfactor) { IosGl.glBlendFunc(sfactor, dfactor); }
    @Override public void glBlendFuncSeparate(int sRGB, int dRGB, int sA, int dA) { IosGl.glBlendFuncSeparate(sRGB, dRGB, sA, dA); }
    @Override public void glBlitFramebuffer(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter) {
        IosGl.glBlitFramebuffer(srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
    }
    @Override public void glBufferData(int target, FloatBuffer data, int usage) { IosGl.glBufferData(target, bytes(data, Float.BYTES), address(data), usage); }
    @Override public void glBufferData(int target, long size, int usage) { IosGl.glBufferData(target, size, 0L, usage); }
    @Override public void glBufferSubData(int target, long offset, ByteBuffer data) { IosGl.glBufferSubData(target, offset, bytes(data, 1), address(data)); }
    @Override public void glBufferSubData(int target, long offset, FloatBuffer data) { IosGl.glBufferSubData(target, offset, bytes(data, Float.BYTES), address(data)); }
    @Override public void glCopyTexImage2D(int target, int level, int internalformat, int x, int y, int width, int height, int border) {
        IosGl.glCopyTexImage2D(target, level, internalformat, x, y, width, height, border);
    }
    @Override public void glCopyTexSubImage2D(int target, int level, int xoffset, int yoffset, int x, int y, int width, int height) {
        IosGl.glCopyTexSubImage2D(target, level, xoffset, yoffset, x, y, width, height);
    }
    @Override public int glCheckFramebufferStatus(int target) { return IosGl.glCheckFramebufferStatus(target); }
    @Override public void glClear(int mask) { IosGl.glClear(mask); }
    @Override public void glClearBufferfv(int buffer, int drawbuffer, FloatBuffer value) { IosGl.glClearBufferfv(buffer, drawbuffer, address(value)); }
    @Override public void glClearColor(float r, float g, float bl, float a) { IosGl.glClearColor(r, g, bl, a); }
    @Override public void glClearStencil(int s) { IosGl.glClearStencil(s); }
    @Override public int glClientWaitSync(long sync, int flags, long timeout) { return IosGl.glClientWaitSync(sync, flags, timeout); }
    @Override public void glColorMask(boolean r, boolean g, boolean bl, boolean a) { IosGl.glColorMask(b(r), b(g), b(bl), b(a)); }
    @Override public void glCompileShader(int shader) { IosGl.glCompileShader(shader); }
    @Override public int glCreateProgram() { return IosGl.glCreateProgram(); }
    @Override public int glCreateShader(int type) { return IosGl.glCreateShader(type); }
    @Override public void glDeleteBuffers(int buffer) { IosGl.glDeleteBuffer(buffer); }
    @Override public void glDeleteFramebuffers(int framebuffer) { IosGl.glDeleteFramebuffer(framebuffer); }
    @Override public void glDeleteProgram(int program) { IosGl.glDeleteProgram(program); }
    @Override public void glDeleteRenderbuffers(int renderbuffer) { IosGl.glDeleteRenderbuffer(renderbuffer); }
    @Override public void glDeleteShader(int shader) { IosGl.glDeleteShader(shader); }
    @Override public void glDeleteSync(long sync) { IosGl.glDeleteSync(sync); }
    @Override public void glDeleteTextures(int texture) { IosGl.glDeleteTexture(texture); }
    @Override public void glDeleteVertexArrays(int array) { IosGl.glDeleteVertexArray(array); }
    @Override public void glDepthMask(boolean flag) { IosGl.glDepthMask(b(flag)); }
    @Override public void glDetachShader(int program, int shader) { IosGl.glDetachShader(program, shader); }
    @Override public void glDisable(int target) { IosGl.glDisable(target); }
    @Override public void glDisableVertexAttribArray(int index) { IosGl.glDisableVertexAttribArray(index); }
    @Override public void glDrawArrays(int mode, int first, int count) { IosGl.glDrawArrays(mode, first, count); }
    @Override public void glDrawArraysInstanced(int mode, int first, int count, int primcount) { IosGl.glDrawArraysInstanced(mode, first, count, primcount); }
    @Override public void glDrawBuffers(int buf) { IosGl.glDrawBuffer(buf); }
    @Override public void glEnable(int target) { IosGl.glEnable(target); }
    @Override public void glEnableVertexAttribArray(int index) { IosGl.glEnableVertexAttribArray(index); }
    @Override public long glFenceSync(int condition, int flags) { return IosGl.glFenceSync(condition, flags); }
    @Override public void glFinish() { IosGl.glFinish(); }
    @Override public void glFlush() { IosGl.glFlush(); }
    @Override public void glFramebufferRenderbuffer(int target, int attachment, int rbTarget, int renderbuffer) { IosGl.glFramebufferRenderbuffer(target, attachment, rbTarget, renderbuffer); }
    @Override public void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) { IosGl.glFramebufferTexture2D(target, attachment, textarget, texture, level); }
    @Override public int glGenBuffers() { return IosGl.glGenBuffer(); }
    @Override public int glGenFramebuffers() { return IosGl.glGenFramebuffer(); }
    @Override public int glGenRenderbuffers() { return IosGl.glGenRenderbuffer(); }
    @Override public int glGenTextures() { return IosGl.glGenTexture(); }
    @Override public int glGenVertexArrays() { return IosGl.glGenVertexArray(); }
    @Override public void glGenerateMipmap(int target) { IosGl.glGenerateMipmap(target); }
    @Override public int glGetAttribLocation(int program, CharSequence name) { return IosGl.glGetAttribLocation(program, cString(name)); }

    @Override public boolean glGetBoolean(int pname) {
        ByteBuffer out = scratch(16);
        IosGl.glGetBooleanv(pname, address(out));
        return out.get(0) != 0;
    }

    @Override public void glGetBooleanv(int pname, ByteBuffer params) {
        ByteBuffer out = scratch(16);
        IosGl.glGetBooleanv(pname, address(out));
        int count = pname == GL_COLOR_WRITEMASK ? 4 : 1;
        for (int i = 0; i < count; i++) params.put(params.position() + i, (byte) (out.get(i) != 0 ? 1 : 0));
    }

    @Override public int glGetError() { return IosGl.glGetError(); }

    @Override public void glGetFloatv(int pname, float[] params) {
        ByteBuffer out = scratch(4096);
        IosGl.glGetFloatv(pname, address(out));
        out.asFloatBuffer().get(0, params, 0, Math.min(params.length, 1024));
    }

    @Override public int glGetFramebufferAttachmentParameteri(int target, int attachment, int pname) {
        return IosGl.glGetFramebufferAttachmentParameteri(target, attachment, pname);
    }

    @Override public int glGetInteger(int pname) {
        ByteBuffer out = scratch(4096);
        IosGl.glGetIntegerv(pname, address(out));
        return out.getInt(0);
    }

    @Override public void glGetIntegerv(int pname, IntBuffer params) { IosGl.glGetIntegerv(pname, address(params)); }

    @Override public void glGetIntegerv(int pname, int[] params) {
        ByteBuffer out = scratch(4096);
        IosGl.glGetIntegerv(pname, address(out));
        out.asIntBuffer().get(0, params, 0, Math.min(params.length, 1024));
    }

    @Override public String glGetProgramInfoLog(int program) {
        int length = IosGl.glGetProgrami(program, GL_INFO_LOG_LENGTH);
        if (length <= 0) return "";
        ByteBuffer out = scratch(length + 1);
        return readString(IosGl.glGetProgramInfoLog(program, address(out), length + 1));
    }

    @Override public int glGetProgrami(int program, int pname) { return IosGl.glGetProgrami(program, pname); }
    @Override public int glGetRenderbufferParameteri(int target, int pname) { return IosGl.glGetRenderbufferParameteri(target, pname); }

    @Override public String glGetShaderInfoLog(int shader) {
        int length = IosGl.glGetShaderi(shader, GL_INFO_LOG_LENGTH);
        if (length <= 0) return "";
        ByteBuffer out = scratch(length + 1);
        return readString(IosGl.glGetShaderInfoLog(shader, address(out), length + 1));
    }

    @Override public int glGetShaderi(int shader, int pname) { return IosGl.glGetShaderi(shader, pname); }

    @Override public String glGetString(int name) {
        ByteBuffer out = scratch(16 * 1024);
        int length = IosGl.glGetString(name, address(out), out.capacity());
        if (length < 0) return null;
        if (length >= out.capacity()) {
            out = scratch(length + 1);
            length = IosGl.glGetString(name, address(out), length + 1);
        }
        return readString(length);
    }

    @Override public int glGetTexParameteri(int target, int pname) { return IosGl.glGetTexParameteri(target, pname); }
    @Override public int glGetUniformLocation(int program, CharSequence name) { return IosGl.glGetUniformLocation(program, cString(name)); }
    @Override public float glGetUniformf(int program, int location) { return IosGl.glGetUniformf(program, location); }
    @Override public int glGetUniformi(int program, int location) { return IosGl.glGetUniformi(program, location); }
    @Override public boolean glIsEnabled(int cap) { return IosGl.glIsEnabled(cap) != 0; }
    @Override public boolean glIsTexture(int texture) { return IosGl.glIsTexture(texture) != 0; }
    @Override public void glLinkProgram(int program) { IosGl.glLinkProgram(program); }

    @Override public ByteBuffer glMapBufferRange(int target, long offset, long length, int access, ByteBuffer reuse) {
        long pointer = IosGl.glMapBufferRange(target, offset, length, access);
        if (pointer == 0) return null;
        return CTypeConversion.asByteBuffer(WordFactory.pointer(pointer), Math.toIntExact(length)).order(ByteOrder.nativeOrder());
    }

    @Override public void glPixelStorei(int pname, int param) { IosGl.glPixelStorei(pname, param); }
    @Override public void glReadBuffer(int src) { IosGl.glReadBuffer(src); }
    @Override public void glReadPixels(int x, int y, int width, int height, int format, int type, ByteBuffer pixels) {
        IosGl.glReadPixels(x, y, width, height, format, type, address(pixels));
    }
    @Override public void glReadPixels(int x, int y, int width, int height, int format, int type, long pixels) {
        IosGl.glReadPixels(x, y, width, height, format, type, pixels);
    }
    @Override public void glRenderbufferStorage(int target, int internalformat, int width, int height) { IosGl.glRenderbufferStorage(target, internalformat, width, height); }
    @Override public void glRenderbufferStorageMultisample(int target, int samples, int internalformat, int width, int height) {
        IosGl.glRenderbufferStorageMultisample(target, samples, internalformat, width, height);
    }
    @Override public void glScissor(int x, int y, int width, int height) { IosGl.glScissor(x, y, width, height); }
    @Override public void glShaderSource(int shader, CharSequence string) { IosGl.glShaderSource(shader, cString(string)); }
    @Override public void glStencilFunc(int func, int ref, int mask) { IosGl.glStencilFunc(func, ref, mask); }
    @Override public void glStencilFuncSeparate(int face, int func, int ref, int mask) { IosGl.glStencilFuncSeparate(face, func, ref, mask); }
    @Override public void glStencilMask(int mask) { IosGl.glStencilMask(mask); }
    @Override public void glStencilMaskSeparate(int face, int mask) { IosGl.glStencilMaskSeparate(face, mask); }
    @Override public void glStencilOp(int sfail, int dpfail, int dppass) { IosGl.glStencilOp(sfail, dpfail, dppass); }
    @Override public void glStencilOpSeparate(int face, int sfail, int dpfail, int dppass) { IosGl.glStencilOpSeparate(face, sfail, dpfail, dppass); }
    @Override public void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, ByteBuffer pixels) {
        IosGl.glTexImage2D(target, level, internalformat, width, height, border, format, type, address(pixels));
    }
    @Override public void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, FloatBuffer pixels) {
        IosGl.glTexImage2D(target, level, internalformat, width, height, border, format, type, address(pixels));
    }
    @Override public void glTexParameteri(int target, int pname, int param) { IosGl.glTexParameteri(target, pname, param); }
    @Override public void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, ByteBuffer pixels) {
        IosGl.glTexSubImage2D(target, level, xoffset, yoffset, width, height, format, type, address(pixels));
    }
    @Override public void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, FloatBuffer pixels) {
        IosGl.glTexSubImage2D(target, level, xoffset, yoffset, width, height, format, type, address(pixels));
    }
    @Override public void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, long pixels) {
        // A pixel-unpack buffer is bound: the "pointer" is a byte offset into it.
        IosGl.glTexSubImage2D(target, level, xoffset, yoffset, width, height, format, type, pixels);
    }
    @Override public void glUniform1f(int location, float v0) { IosGl.glUniform1f(location, v0); }
    @Override public void glUniform1i(int location, int v0) { IosGl.glUniform1i(location, v0); }
    @Override public void glUniform1ui(int location, int v0) { IosGl.glUniform1ui(location, v0); }
    @Override public void glUniform2f(int location, float v0, float v1) { IosGl.glUniform2f(location, v0, v1); }
    @Override public void glUniform2i(int location, int v0, int v1) { IosGl.glUniform2i(location, v0, v1); }
    @Override public void glUniform3f(int location, float v0, float v1, float v2) { IosGl.glUniform3f(location, v0, v1, v2); }
    @Override public void glUniform4f(int location, float v0, float v1, float v2, float v3) { IosGl.glUniform4f(location, v0, v1, v2, v3); }
    @Override public void glUniform4i(int location, int v0, int v1, int v2, int v3) { IosGl.glUniform4i(location, v0, v1, v2, v3); }

    @Override public void glUniform1fv(int location, float[] value) {
        ByteBuffer out = scratch(value.length * Float.BYTES);
        out.asFloatBuffer().put(value);
        IosGl.glUniform1fv(location, value.length, address(out));
    }

    @Override public void glUniformMatrix4fv(int location, boolean transpose, float[] value) {
        ByteBuffer out = scratch(value.length * Float.BYTES);
        out.asFloatBuffer().put(value);
        IosGl.glUniformMatrix4fv(location, value.length / 16, b(transpose), address(out));
    }

    @Override public boolean glUnmapBuffer(int target) { return IosGl.glUnmapBuffer(target) != 0; }
    @Override public void glUseProgram(int program) { IosGl.glUseProgram(program); }
    @Override public void glVertexAttribDivisor(int index, int divisor) { IosGl.glVertexAttribDivisor(index, divisor); }
    @Override public void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long pointer) {
        IosGl.glVertexAttribPointer(index, size, type, b(normalized), stride, pointer);
    }
    @Override public void glViewport(int x, int y, int w, int h) { IosGl.glViewport(x, y, w, h); }
}
