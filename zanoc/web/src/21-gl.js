// ---- talking to the graphics card ----------------------------------------------

const GL = {
  gl: null,

  start(canvas) {
    const gl = canvas.getContext('webgl2', { antialias: false, alpha: false, depth: false, powerPreference: 'high-performance', preserveDrawingBuffer: false });
    if (!gl) throw new Error('no webgl2');
    GL.gl = gl;
    gl.getExtension('EXT_color_buffer_float');
    return gl;
  },

  program(vertex, fragment, names) {
    const gl = GL.gl, p = gl.createProgram();
    for (const [type, text] of [[gl.VERTEX_SHADER, vertex], [gl.FRAGMENT_SHADER, fragment]]) {
      const s = gl.createShader(type);
      gl.shaderSource(s, '#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;\n' + text);
      gl.compileShader(s);
      if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s) + '\n' + text.split('\n').map((l, i) => `${i + 5}: ${l}`).join('\n').slice(0, 6000));
      gl.attachShader(p, s);
    }
    (names || []).forEach((n, i) => gl.bindAttribLocation(p, i, n));
    gl.linkProgram(p);
    if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(p));
    const at = {}, n = gl.getProgramParameter(p, gl.ACTIVE_UNIFORMS);
    for (let i = 0; i < n; i++) {
      const u = gl.getActiveUniform(p, i), name = u.name.replace('[0]', '');
      at[name] = { place: gl.getUniformLocation(p, u.name), type: u.type, size: u.size };
    }
    return { p, at };
  },

  use(prog, values) {
    const gl = GL.gl;
    gl.useProgram(prog.p);
    let unit = 0;
    for (const name in prog.at) {
      const { place, type, size } = prog.at[name], v = values[name];
      if (v === undefined) continue;
      switch (type) {
        case gl.FLOAT: size > 1 ? gl.uniform1fv(place, v) : gl.uniform1f(place, v); break;
        case gl.FLOAT_VEC2: gl.uniform2fv(place, v); break;
        case gl.FLOAT_VEC3: gl.uniform3fv(place, v); break;
        case gl.FLOAT_VEC4: gl.uniform4fv(place, v); break;
        case gl.FLOAT_MAT4: gl.uniformMatrix4fv(place, false, v); break;
        case gl.INT: case gl.BOOL: gl.uniform1i(place, v); break;
        case gl.SAMPLER_2D:
          gl.activeTexture(gl.TEXTURE0 + unit);
          gl.bindTexture(gl.TEXTURE_2D, v);
          gl.uniform1i(place, unit++);
          break;
        default: throw new Error('uniform ' + name);
      }
    }
  },

  texture(source, { wrap = false, mips = true, linear = true, format } = {}) {
    const gl = GL.gl, t = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, t);
    if (source) {
      gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, true);
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, source);
      gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false);
      if (mips) gl.generateMipmap(gl.TEXTURE_2D);
    }
    const w = wrap ? gl.REPEAT : gl.CLAMP_TO_EDGE;
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, w);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, w);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, linear ? gl.LINEAR : gl.NEAREST);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, !linear ? gl.NEAREST : mips && source ? gl.LINEAR_MIPMAP_LINEAR : gl.LINEAR);
    const ext = gl.getExtension('EXT_texture_filter_anisotropic');
    if (ext && mips && source) gl.texParameterf(gl.TEXTURE_2D, ext.TEXTURE_MAX_ANISOTROPY_EXT, 4);
    return t;
  },

  repaint(t, source, mips = true) {
    const gl = GL.gl;
    gl.bindTexture(gl.TEXTURE_2D, t);
    gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, true);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, source);
    gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false);
    if (mips) gl.generateMipmap(gl.TEXTURE_2D);
  },

  floats(n, m, data, channels = 1) {
    const gl = GL.gl, t = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, t);
    gl.texImage2D(gl.TEXTURE_2D, 0, channels === 1 ? gl.R32F : gl.RGBA32F, n, m, 0, channels === 1 ? gl.RED : gl.RGBA, gl.FLOAT, data);
    for (const k of [gl.TEXTURE_WRAP_S, gl.TEXTURE_WRAP_T]) gl.texParameteri(gl.TEXTURE_2D, k, gl.CLAMP_TO_EDGE);
    for (const k of [gl.TEXTURE_MIN_FILTER, gl.TEXTURE_MAG_FILTER]) gl.texParameteri(gl.TEXTURE_2D, k, gl.NEAREST);
    return t;
  },

  /** A mesh from interleaved floats. parts: [[size, divisor], ...] in attribute order. */
  mesh(data, parts, index, dynamic) {
    const gl = GL.gl, vao = gl.createVertexArray(), vbo = gl.createBuffer();
    gl.bindVertexArray(vao);
    gl.bindBuffer(gl.ARRAY_BUFFER, vbo);
    gl.bufferData(gl.ARRAY_BUFFER, data, dynamic ? gl.DYNAMIC_DRAW : gl.STATIC_DRAW);
    const stride = parts.reduce((s, n) => s + n, 0) * 4;
    let off = 0;
    parts.forEach((n, i) => {
      gl.enableVertexAttribArray(i);
      gl.vertexAttribPointer(i, n, gl.FLOAT, false, stride, off);
      off += n * 4;
    });
    let count = data.length / (stride / 4), ibo = null;
    if (index) {
      ibo = gl.createBuffer();
      gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, ibo);
      gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, index, gl.STATIC_DRAW);
      count = index.length;
    }
    gl.bindVertexArray(null);
    return { vao, vbo, ibo, count, stride, long: index instanceof Uint32Array };
  },

  /** One little shape drawn many times. */
  crowd(shape, shapeSize, data, parts) {
    const gl = GL.gl, vao = gl.createVertexArray(), a = gl.createBuffer(), b = gl.createBuffer();
    gl.bindVertexArray(vao);
    gl.bindBuffer(gl.ARRAY_BUFFER, a);
    gl.bufferData(gl.ARRAY_BUFFER, shape, gl.STATIC_DRAW);
    gl.enableVertexAttribArray(0);
    gl.vertexAttribPointer(0, shapeSize, gl.FLOAT, false, 0, 0);
    gl.bindBuffer(gl.ARRAY_BUFFER, b);
    gl.bufferData(gl.ARRAY_BUFFER, data, gl.DYNAMIC_DRAW);
    const stride = parts.reduce((s, n) => s + n, 0) * 4;
    let off = 0;
    parts.forEach((n, i) => {
      gl.enableVertexAttribArray(i + 1);
      gl.vertexAttribPointer(i + 1, n, gl.FLOAT, false, stride, off);
      gl.vertexAttribDivisor(i + 1, 1);
      off += n * 4;
    });
    gl.bindVertexArray(null);
    return { vao, data: b, corners: shape.length / shapeSize, count: data.length / (stride / 4), stride };
  },

  refill(crowd, data) {
    const gl = GL.gl;
    gl.bindBuffer(gl.ARRAY_BUFFER, crowd.data);
    gl.bufferData(gl.ARRAY_BUFFER, data, gl.DYNAMIC_DRAW);
    crowd.count = data.length / (crowd.stride / 4);
  },

  draw(m) {
    const gl = GL.gl;
    gl.bindVertexArray(m.vao);
    if (m.ibo) gl.drawElements(gl.TRIANGLES, m.count, m.long ? gl.UNSIGNED_INT : gl.UNSIGNED_SHORT, 0);
    else gl.drawArrays(gl.TRIANGLES, 0, m.count);
    gl.bindVertexArray(null);
  },

  drawCrowd(c) {
    if (!c.count) return;
    const gl = GL.gl;
    gl.bindVertexArray(c.vao);
    gl.drawArraysInstanced(gl.TRIANGLES, 0, c.corners, c.count);
    gl.bindVertexArray(null);
  },

  target(w, h, { samples = 0, depth = true, format } = {}) {
    const gl = GL.gl, o = { w, h, samples };
    o.tex = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, o.tex);
    gl.texStorage2D(gl.TEXTURE_2D, 1, format || gl.RGBA8, w, h);
    for (const k of [gl.TEXTURE_WRAP_S, gl.TEXTURE_WRAP_T]) gl.texParameteri(gl.TEXTURE_2D, k, gl.CLAMP_TO_EDGE);
    for (const k of [gl.TEXTURE_MIN_FILTER, gl.TEXTURE_MAG_FILTER]) gl.texParameteri(gl.TEXTURE_2D, k, gl.LINEAR);
    o.fb = gl.createFramebuffer();
    gl.bindFramebuffer(gl.FRAMEBUFFER, o.fb);
    gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, o.tex, 0);
    if (samples) {
      o.many = gl.createFramebuffer();
      gl.bindFramebuffer(gl.FRAMEBUFFER, o.many);
      o.colour = gl.createRenderbuffer();
      gl.bindRenderbuffer(gl.RENDERBUFFER, o.colour);
      gl.renderbufferStorageMultisample(gl.RENDERBUFFER, samples, gl.RGBA8, w, h);
      gl.framebufferRenderbuffer(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.RENDERBUFFER, o.colour);
    }
    if (depth) {
      o.depth = gl.createRenderbuffer();
      gl.bindRenderbuffer(gl.RENDERBUFFER, o.depth);
      if (samples) gl.renderbufferStorageMultisample(gl.RENDERBUFFER, samples, gl.DEPTH_COMPONENT24, w, h);
      else gl.renderbufferStorage(gl.RENDERBUFFER, gl.DEPTH_COMPONENT24, w, h);
      gl.framebufferRenderbuffer(gl.FRAMEBUFFER, gl.DEPTH_ATTACHMENT, gl.RENDERBUFFER, o.depth);
    }
    gl.bindFramebuffer(gl.FRAMEBUFFER, null);
    return o;
  },

  into(o) {
    const gl = GL.gl;
    gl.bindFramebuffer(gl.FRAMEBUFFER, o ? o.many || o.fb : null);
    gl.viewport(0, 0, o ? o.w : gl.drawingBufferWidth, o ? o.h : gl.drawingBufferHeight);
  },

  resolve(o) {
    if (!o.many) return;
    const gl = GL.gl;
    gl.bindFramebuffer(gl.READ_FRAMEBUFFER, o.many);
    gl.bindFramebuffer(gl.DRAW_FRAMEBUFFER, o.fb);
    gl.blitFramebuffer(0, 0, o.w, o.h, 0, 0, o.w, o.h, gl.COLOR_BUFFER_BIT, gl.NEAREST);
  },

  forget(o) {
    const gl = GL.gl;
    gl.deleteTexture(o.tex);
    gl.deleteFramebuffer(o.fb);
    if (o.many) gl.deleteFramebuffer(o.many);
    if (o.colour) gl.deleteRenderbuffer(o.colour);
    if (o.depth) gl.deleteRenderbuffer(o.depth);
  },
};
