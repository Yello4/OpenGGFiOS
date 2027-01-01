#!/usr/bin/env python3
"""Generates the GL ES 3.0 glue between the Java driver and iOS OpenGLES.framework.

Outputs ios/java/com/openggf/ios/IosGl.java (@CFunction declarations) and ios/native/ogf_gl_gen.c
(plain C wrappers). Every wrapper takes only int/float/int64 so the Java/C boundary never carries
GLboolean or pointer types. Hand-written wrappers with framebuffer remapping live in ogf_gl.c.
Run: python3 ios/tools/gen_gl.py
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
# (return, name, params) with types: i=int, f=float, b=GLboolean passed as int
SIMPLE = [
    ('v', 'glActiveTexture', 'i'), ('v', 'glAttachShader', 'ii'), ('v', 'glBindBuffer', 'ii'),
    ('v', 'glBindRenderbuffer', 'ii'), ('v', 'glBindSampler', 'ii'), ('v', 'glBindTexture', 'ii'),
    ('v', 'glBindVertexArray', 'i'), ('v', 'glBlendEquation', 'i'), ('v', 'glBlendEquationSeparate', 'ii'),
    ('v', 'glBlendFunc', 'ii'), ('v', 'glBlendFuncSeparate', 'iiii'), ('v', 'glBlitFramebuffer', 'iiiiiiiiii'),
    ('v', 'glCopyTexImage2D', 'iiiiiiii'), ('v', 'glCopyTexSubImage2D', 'iiiiiiii'),
    ('i', 'glCheckFramebufferStatus', 'i'), ('v', 'glClear', 'i'), ('v', 'glClearColor', 'ffff'),
    ('v', 'glClearStencil', 'i'), ('v', 'glColorMask', 'bbbb'), ('v', 'glCompileShader', 'i'),
    ('i', 'glCreateProgram', ''), ('i', 'glCreateShader', 'i'), ('v', 'glDeleteProgram', 'i'),
    ('v', 'glDeleteShader', 'i'), ('v', 'glDepthMask', 'b'), ('v', 'glDetachShader', 'ii'),
    ('v', 'glDisable', 'i'), ('v', 'glDisableVertexAttribArray', 'i'), ('v', 'glDrawArrays', 'iii'),
    ('v', 'glDrawArraysInstanced', 'iiii'), ('v', 'glEnable', 'i'), ('v', 'glEnableVertexAttribArray', 'i'),
    ('v', 'glFinish', ''), ('v', 'glFlush', ''), ('v', 'glFramebufferRenderbuffer', 'iiii'),
    ('v', 'glFramebufferTexture2D', 'iiiii'), ('v', 'glGenerateMipmap', 'i'), ('i', 'glGetError', ''),
    ('b', 'glIsEnabled', 'i'), ('b', 'glIsTexture', 'i'), ('v', 'glLinkProgram', 'i'),
    ('v', 'glPixelStorei', 'ii'), ('v', 'glRenderbufferStorage', 'iiii'),
    ('v', 'glRenderbufferStorageMultisample', 'iiiii'), ('v', 'glScissor', 'iiii'),
    ('v', 'glStencilFunc', 'iii'), ('v', 'glStencilFuncSeparate', 'iiii'), ('v', 'glStencilMask', 'i'),
    ('v', 'glStencilMaskSeparate', 'ii'), ('v', 'glStencilOp', 'iii'), ('v', 'glStencilOpSeparate', 'iiii'),
    ('v', 'glTexParameteri', 'iii'), ('v', 'glUniform1f', 'if'), ('v', 'glUniform1i', 'ii'),
    ('v', 'glUniform1ui', 'ii'), ('v', 'glUniform2f', 'iff'), ('v', 'glUniform2i', 'iii'),
    ('v', 'glUniform3f', 'ifff'), ('v', 'glUniform4f', 'iffff'), ('v', 'glUniform4i', 'iiiii'),
    ('b', 'glUnmapBuffer', 'i'), ('v', 'glUseProgram', 'i'), ('v', 'glVertexAttribDivisor', 'ii'),
    ('v', 'glViewport', 'iiii'),
]
# Hand-written in ogf_gl.c; only declared here. Types: i=int, f=float, l=int64 (address/size/sync)
CUSTOM = [
    ('v', 'glBindFramebuffer', 'ii'), ('v', 'glDeleteFramebuffer', 'i'), ('v', 'glDrawBuffer', 'i'),
    ('v', 'glReadBuffer', 'i'), ('v', 'glGetIntegerv', 'il'), ('i', 'glGetFramebufferAttachmentParameteri', 'iii'),
    ('v', 'glBufferData', 'illi'), ('v', 'glBufferSubData', 'illl'), ('v', 'glClearBufferfv', 'iil'),
    ('i', 'glClientWaitSync', 'lil'), ('v', 'glDeleteSync', 'l'), ('l', 'glFenceSync', 'ii'),
    ('v', 'glDeleteBuffer', 'i'), ('v', 'glDeleteTexture', 'i'), ('v', 'glDeleteRenderbuffer', 'i'),
    ('v', 'glDeleteVertexArray', 'i'), ('i', 'glGenBuffer', ''), ('i', 'glGenFramebuffer', ''),
    ('i', 'glGenRenderbuffer', ''), ('i', 'glGenTexture', ''), ('i', 'glGenVertexArray', ''),
    ('v', 'glBindAttribLocation', 'iil'), ('i', 'glGetAttribLocation', 'il'), ('i', 'glGetUniformLocation', 'il'),
    ('v', 'glGetBooleanv', 'il'), ('v', 'glGetFloatv', 'il'), ('i', 'glGetProgrami', 'ii'),
    ('i', 'glGetShaderi', 'ii'), ('i', 'glGetRenderbufferParameteri', 'ii'), ('i', 'glGetTexParameteri', 'ii'),
    ('f', 'glGetUniformf', 'ii'), ('i', 'glGetUniformi', 'ii'), ('i', 'glGetProgramInfoLog', 'ili'),
    ('i', 'glGetShaderInfoLog', 'ili'), ('i', 'glGetString', 'ili'), ('v', 'glShaderSource', 'il'),
    ('l', 'glMapBufferRange', 'illi'), ('v', 'glReadPixels', 'iiiiiil'), ('v', 'glTexImage2D', 'iiiiiiiil'),
    ('v', 'glTexSubImage2D', 'iiiiiiiil'), ('v', 'glUniform1fv', 'iil'), ('v', 'glUniformMatrix4fv', 'iiil'),
    ('v', 'glVertexAttribPointer', 'iiiiil'),
]
JAVA_T = {'v': 'void', 'i': 'int', 'f': 'float', 'b': 'int', 'l': 'long'}
C_T = {'v': 'void', 'i': 'int', 'f': 'float', 'b': 'int', 'l': 'int64_t'}

def java_decl(ret, name, params):
    args = ', '.join(f'{JAVA_T[t]} a{i}' for i, t in enumerate(params))
    return f'    @CFunction("ogf_{name}") static native {JAVA_T[ret]} {name}({args});'

def c_wrapper(ret, name, params):
    args = ', '.join(f'{C_T[t]} a{i}' for i, t in enumerate(params)) or 'void'
    call_args = ', '.join(f'(GLboolean) (a{i} != 0)' if t == 'b' else f'a{i}' for i, t in enumerate(params))
    call = f'{name}({call_args})'
    if ret == 'v':
        body = f'{call};'
    elif ret == 'b':
        body = f'return {call} ? 1 : 0;'
    else:
        body = f'return (int) {call};'
    return f'{C_T[ret]} ogf_{name}({args}) {{ {body} }}'

java = ['// Generated by ios/tools/gen_gl.py. Do not edit.', 'package com.openggf.ios;', '',
        'import org.graalvm.nativeimage.c.function.CFunction;', '',
        '/** GL ES 3.0 entry points of the iOS host. Booleans travel as int, pointers as long addresses. */',
        'final class IosGl {', '    private IosGl() { }', '']
java += [java_decl(*s) for s in SIMPLE] + [''] + [java_decl(*s) for s in CUSTOM] + ['}', '']
(ROOT / 'java/com/openggf/ios/IosGl.java').write_text('\n'.join(java))
c = ['// Generated by ios/tools/gen_gl.py. Do not edit.', '#define GLES_SILENCE_DEPRECATION 1',
     '#include <stdint.h>', '#include <OpenGLES/ES3/gl.h>', '#include <OpenGLES/ES3/glext.h>', '']
c += [c_wrapper(*s) for s in SIMPLE] + ['']
(ROOT / 'native/ogf_gl_gen.c').write_text('\n'.join(c))
print(len(SIMPLE), 'simple,', len(CUSTOM), 'custom')
