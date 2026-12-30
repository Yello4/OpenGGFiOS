// Hand-written GL ES 3.0 glue for OpenGGF on iOS.
//
// iOS has no window-system framebuffer 0: the host renders into its own framebuffer object whose
// colour renderbuffer is backed by the CAEAGLLayer. The engine was written for EGL/desktop GL, where
// binding 0 means "the screen". These wrappers translate 0 <-> the host framebuffer in both
// directions so the engine never sees the difference.
#define GLES_SILENCE_DEPRECATION 1
#include <stdint.h>
#include <string.h>
#include <OpenGLES/ES3/gl.h>
#include <OpenGLES/ES3/glext.h>

GLuint ogf_gl_default_fbo = 0;

static inline GLuint to_real(GLuint fb) { return fb == 0 ? ogf_gl_default_fbo : fb; }
static inline GLint to_engine(GLint fb) { return (ogf_gl_default_fbo != 0 && fb == (GLint) ogf_gl_default_fbo) ? 0 : fb; }

static GLint binding(GLenum pname) { GLint value = 0; glGetIntegerv(pname, &value); return value; }

void ogf_glBindFramebuffer(int target, int framebuffer) { glBindFramebuffer(target, to_real((GLuint) framebuffer)); }

void ogf_glDeleteFramebuffer(int framebuffer) {
    if (framebuffer == 0 || (GLuint) framebuffer == ogf_gl_default_fbo) return;
    GLuint name = (GLuint) framebuffer;
    glDeleteFramebuffers(1, &name);
}

// GL_BACK names the window's colour buffer. On the host framebuffer it is colour attachment 0.
void ogf_glDrawBuffer(int buffer) {
    GLenum value = (GLenum) buffer;
    if (value == GL_BACK && (GLuint) binding(GL_DRAW_FRAMEBUFFER_BINDING) == ogf_gl_default_fbo) value = GL_COLOR_ATTACHMENT0;
    glDrawBuffers(1, &value);
}

void ogf_glReadBuffer(int buffer) {
    GLenum value = (GLenum) buffer;
    if (value == GL_BACK && (GLuint) binding(GL_READ_FRAMEBUFFER_BINDING) == ogf_gl_default_fbo) value = GL_COLOR_ATTACHMENT0;
    glReadBuffer(value);
}

void ogf_glGetIntegerv(int pname, int64_t out) {
    GLint *values = (GLint *) (intptr_t) out;
    glGetIntegerv((GLenum) pname, values);
    switch (pname) {
        case GL_DRAW_FRAMEBUFFER_BINDING: // == GL_FRAMEBUFFER_BINDING
        case GL_READ_FRAMEBUFFER_BINDING:
            values[0] = to_engine(values[0]);
            break;
        case GL_READ_BUFFER:
            if (values[0] == GL_COLOR_ATTACHMENT0 && (GLuint) binding(GL_READ_FRAMEBUFFER_BINDING) == ogf_gl_default_fbo) values[0] = GL_BACK;
            break;
        case GL_DRAW_BUFFER0:
            if (values[0] == GL_COLOR_ATTACHMENT0 && (GLuint) binding(GL_DRAW_FRAMEBUFFER_BINDING) == ogf_gl_default_fbo) values[0] = GL_BACK;
            break;
        default:
            break;
    }
}

int ogf_glGetFramebufferAttachmentParameteri(int target, int attachment, int pname) {
    GLenum bindingName = target == GL_READ_FRAMEBUFFER ? GL_READ_FRAMEBUFFER_BINDING : GL_DRAW_FRAMEBUFFER_BINDING;
    GLenum real = (GLenum) attachment;
    if ((GLuint) binding(bindingName) == ogf_gl_default_fbo) {
        if (real == GL_BACK) real = GL_COLOR_ATTACHMENT0;
        else if (real == GL_DEPTH) real = GL_DEPTH_ATTACHMENT;
        else if (real == GL_STENCIL) real = GL_STENCIL_ATTACHMENT;
    }
    GLint value = 0;
    glGetFramebufferAttachmentParameteriv((GLenum) target, real, (GLenum) pname, &value);
    return value;
}

void ogf_glBufferData(int target, int64_t size, int64_t data, int usage) {
    glBufferData((GLenum) target, (GLsizeiptr) size, (const void *) (intptr_t) data, (GLenum) usage);
}

void ogf_glBufferSubData(int target, int64_t offset, int64_t size, int64_t data) {
    glBufferSubData((GLenum) target, (GLintptr) offset, (GLsizeiptr) size, (const void *) (intptr_t) data);
}

void ogf_glClearBufferfv(int buffer, int drawbuffer, int64_t value) {
    glClearBufferfv((GLenum) buffer, drawbuffer, (const GLfloat *) (intptr_t) value);
}

int ogf_glClientWaitSync(int64_t sync, int flags, int64_t timeout) {
    return (int) glClientWaitSync((GLsync) (intptr_t) sync, (GLbitfield) flags, (GLuint64) timeout);
}

void ogf_glDeleteSync(int64_t sync) { glDeleteSync((GLsync) (intptr_t) sync); }

int64_t ogf_glFenceSync(int condition, int flags) { return (int64_t) (intptr_t) glFenceSync((GLenum) condition, (GLbitfield) flags); }

void ogf_glDeleteBuffer(int name) { GLuint n = (GLuint) name; glDeleteBuffers(1, &n); }
void ogf_glDeleteTexture(int name) { GLuint n = (GLuint) name; glDeleteTextures(1, &n); }
void ogf_glDeleteRenderbuffer(int name) { GLuint n = (GLuint) name; glDeleteRenderbuffers(1, &n); }
void ogf_glDeleteVertexArray(int name) { GLuint n = (GLuint) name; glDeleteVertexArrays(1, &n); }
int ogf_glGenBuffer(void) { GLuint n = 0; glGenBuffers(1, &n); return (int) n; }
int ogf_glGenFramebuffer(void) { GLuint n = 0; glGenFramebuffers(1, &n); return (int) n; }
int ogf_glGenRenderbuffer(void) { GLuint n = 0; glGenRenderbuffers(1, &n); return (int) n; }
int ogf_glGenTexture(void) { GLuint n = 0; glGenTextures(1, &n); return (int) n; }
int ogf_glGenVertexArray(void) { GLuint n = 0; glGenVertexArrays(1, &n); return (int) n; }

void ogf_glBindAttribLocation(int program, int index, int64_t name) {
    glBindAttribLocation((GLuint) program, (GLuint) index, (const GLchar *) (intptr_t) name);
}
int ogf_glGetAttribLocation(int program, int64_t name) { return glGetAttribLocation((GLuint) program, (const GLchar *) (intptr_t) name); }
int ogf_glGetUniformLocation(int program, int64_t name) { return glGetUniformLocation((GLuint) program, (const GLchar *) (intptr_t) name); }

void ogf_glGetBooleanv(int pname, int64_t out) { glGetBooleanv((GLenum) pname, (GLboolean *) (intptr_t) out); }
void ogf_glGetFloatv(int pname, int64_t out) { glGetFloatv((GLenum) pname, (GLfloat *) (intptr_t) out); }

int ogf_glGetProgrami(int program, int pname) { GLint v = 0; glGetProgramiv((GLuint) program, (GLenum) pname, &v); return v; }
int ogf_glGetShaderi(int shader, int pname) { GLint v = 0; glGetShaderiv((GLuint) shader, (GLenum) pname, &v); return v; }
int ogf_glGetRenderbufferParameteri(int target, int pname) { GLint v = 0; glGetRenderbufferParameteriv((GLenum) target, (GLenum) pname, &v); return v; }
int ogf_glGetTexParameteri(int target, int pname) { GLint v = 0; glGetTexParameteriv((GLenum) target, (GLenum) pname, &v); return v; }
float ogf_glGetUniformf(int program, int location) { GLfloat v[16] = {0}; glGetUniformfv((GLuint) program, location, v); return v[0]; }
int ogf_glGetUniformi(int program, int location) { GLint v[16] = {0}; glGetUniformiv((GLuint) program, location, v); return v[0]; }

// Logs and strings: copy into the caller's buffer and return the full length (excluding NUL).
int ogf_glGetProgramInfoLog(int program, int64_t out, int capacity) {
    GLint length = 0; glGetProgramiv((GLuint) program, GL_INFO_LOG_LENGTH, &length);
    if (capacity > 0) { GLsizei written = 0; glGetProgramInfoLog((GLuint) program, capacity, &written, (GLchar *) (intptr_t) out); return written; }
    return length;
}
int ogf_glGetShaderInfoLog(int shader, int64_t out, int capacity) {
    GLint length = 0; glGetShaderiv((GLuint) shader, GL_INFO_LOG_LENGTH, &length);
    if (capacity > 0) { GLsizei written = 0; glGetShaderInfoLog((GLuint) shader, capacity, &written, (GLchar *) (intptr_t) out); return written; }
    return length;
}
int ogf_glGetString(int name, int64_t out, int capacity) {
    const GLubyte *value = glGetString((GLenum) name);
    if (value == NULL) return -1;
    size_t length = strlen((const char *) value);
    if (capacity > 0) {
        size_t copy = length < (size_t) (capacity - 1) ? length : (size_t) (capacity - 1);
        memcpy((void *) (intptr_t) out, value, copy);
        ((char *) (intptr_t) out)[copy] = 0;
    }
    return (int) length;
}

void ogf_glShaderSource(int shader, int64_t source) {
    const GLchar *text = (const GLchar *) (intptr_t) source;
    glShaderSource((GLuint) shader, 1, &text, NULL);
}

int64_t ogf_glMapBufferRange(int target, int64_t offset, int64_t length, int access) {
    return (int64_t) (intptr_t) glMapBufferRange((GLenum) target, (GLintptr) offset, (GLsizeiptr) length, (GLbitfield) access);
}

void ogf_glReadPixels(int x, int y, int width, int height, int format, int type, int64_t pixels) {
    glReadPixels(x, y, width, height, (GLenum) format, (GLenum) type, (void *) (intptr_t) pixels);
}

void ogf_glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, int64_t pixels) {
    glTexImage2D((GLenum) target, level, internalformat, width, height, border, (GLenum) format, (GLenum) type, (const void *) (intptr_t) pixels);
}

void ogf_glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height, int format, int type, int64_t pixels) {
    glTexSubImage2D((GLenum) target, level, xoffset, yoffset, width, height, (GLenum) format, (GLenum) type, (const void *) (intptr_t) pixels);
}

void ogf_glUniform1fv(int location, int count, int64_t value) { glUniform1fv(location, count, (const GLfloat *) (intptr_t) value); }

void ogf_glUniformMatrix4fv(int location, int count, int transpose, int64_t value) {
    glUniformMatrix4fv(location, count, (GLboolean) (transpose != 0), (const GLfloat *) (intptr_t) value);
}

void ogf_glVertexAttribPointer(int index, int size, int type, int normalized, int stride, int64_t pointer) {
    glVertexAttribPointer((GLuint) index, size, (GLenum) type, (GLboolean) (normalized != 0), stride, (const void *) (intptr_t) pointer);
}
