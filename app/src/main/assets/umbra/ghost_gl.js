(function ghostGl() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostGl);

  var VENDOR = 37445;
  var RENDERER = 37446;
  var DIMS = 3386;
  var FLOAT = [36336, 36337, 36338];
  var INT = [36339, 36340, 36341];

  var COMMON = {
    3379: 16384, 34076: 16384, 34024: 16384, 34047: 16, 34921: 16, 36347: 4095, 36348: 30, 35661: 32, 35660: 16, 34930: 16, 36349: 1024
  };
  var COMMON2 = {
    32883: 2048, 35071: 2048, 36063: 8, 35379: 200704, 35374: 60, 35377: 200704, 34852: 8, 36203: 4294967295, 33001: 150000,
    33000: 1048575, 37157: 120, 35373: 12, 35657: 4096, 35077: 7, 36183: 4, 37137: 0, 34045: 15, 35978: 120, 35979: 4, 35968: 4,
    35376: 65536, 35375: 60, 35659: 120, 37154: 128, 35371: 12, 35658: 16384, 35076: -8
  };
  var PROFILES = {
    nv: { gl: { 3386: [32767, 32767], 33902: [1, 1], 33901: [1, 1024] }, gl2: { 36183: 8 } },
    intel: { gl: { 3386: [32767, 32767], 33902: [1, 1], 33901: [1, 1024] }, gl2: {} },
    metal: {
      gl: { 3386: [16384, 16384], 33902: [1, 1], 33901: [1, 511], 36347: 1024, 36348: 31 },
      gl2: { 35374: 24, 35375: 24, 35659: 124, 37157: 124, 37154: 124, 35658: 4096, 35379: 4096, 35377: 4096 }
    },
    mesaIntel: {
      gl: { 3386: [16384, 16384], 33902: [1, 7.375], 33901: [1, 255], 36347: 4096, 36348: 32, 35661: 64 },
      gl2: { 35374: 70, 35375: 72, 35658: 4096, 35379: 229376, 35377: 229376 }
    },
    amd: { gl: { 3386: [32767, 32767], 33902: [1, 1], 33901: [1, 1024] }, gl2: {} },
    mesaAmd: {
      gl: { 3386: [16384, 16384], 33902: [1, 7.9921875], 33901: [1, 8192], 36347: 4096, 36348: 32, 35661: 64 },
      gl2: { 35374: 84, 35375: 84, 35658: 4096, 35379: 229376, 35377: 229376, 36183: 8 }
    }
  };

  var MOBILE_ONLY = ['WEBGL_compressed_texture_pvrtc', 'WEBGL_compressed_texture_etc', 'WEBGL_compressed_texture_etc1', 'WEBGL_compressed_texture_astc'];
  var HIDDEN = { windows: MOBILE_ONLY, mac: MOBILE_ONLY.slice(0, 1), linux: MOBILE_ONLY.slice(0, 1) };

  var GPUS = {
    windows: [
      ['Google Inc. (NVIDIA)', 'ANGLE (NVIDIA, NVIDIA GeForce GTX 1650 Direct3D11 vs_5_0 ps_5_0, D3D11)', 'nvidia', 'turing', 'nv'],
      ['Google Inc. (NVIDIA)', 'ANGLE (NVIDIA, NVIDIA GeForce GTX 1660 SUPER Direct3D11 vs_5_0 ps_5_0, D3D11)', 'nvidia', 'turing', 'nv'],
      ['Google Inc. (NVIDIA)', 'ANGLE (NVIDIA, NVIDIA GeForce RTX 3060 Direct3D11 vs_5_0 ps_5_0, D3D11)', 'nvidia', 'ampere', 'nv'],
      ['Google Inc. (Intel)', 'ANGLE (Intel, Intel(R) UHD Graphics 620 Direct3D11 vs_5_0 ps_5_0, D3D11)', 'intel', 'gen-9', 'intel'],
      ['Google Inc. (Intel)', 'ANGLE (Intel, Intel(R) Iris(R) Xe Graphics Direct3D11 vs_5_0 ps_5_0, D3D11)', 'intel', 'gen-12lp', 'intel']
    ],
    mac: [
      ['Google Inc. (Apple)', 'ANGLE (Apple, ANGLE Metal Renderer: Apple M1, Unspecified Version)', 'apple', 'metal-3', 'metal'],
      ['Google Inc. (Apple)', 'ANGLE (Apple, ANGLE Metal Renderer: Apple M2, Unspecified Version)', 'apple', 'metal-3', 'metal'],
      ['Google Inc. (Apple)', 'ANGLE (Apple, ANGLE Metal Renderer: Apple M1 Pro, Unspecified Version)', 'apple', 'metal-3', 'metal']
    ],
    linux: [
      ['Google Inc. (Intel)', 'ANGLE (Intel, Mesa Intel(R) UHD Graphics 620 (KBL GT2), OpenGL 4.6)', 'intel', 'gen-9', 'mesaIntel'],
      ['Google Inc. (Intel)', 'ANGLE (Intel, Mesa Intel(R) Xe Graphics (TGL GT2), OpenGL 4.6)', 'intel', 'gen-12lp', 'mesaIntel'],
      ['Google Inc. (AMD)', 'ANGLE (AMD, AMD Radeon Graphics (renoir, LLVM 15.0.7, DRM 3.49), OpenGL 4.6)', 'amd', 'gcn-5', 'mesaAmd']
    ]
  };

  var ARCHS = [
    [/Ada Generation|GeForce RTX 40/i, 'ada-lovelace'],
    [/GeForce RTX 30|RTX A\d/i, 'ampere'],
    [/GeForce RTX 20|GTX 16/i, 'turing'],
    [/Arc\(TM\) Graphics/i, 'xe-lpg'],
    [/Iris\(R\) Xe|Xe Graphics|UHD Graphics 7[37]0|UHD Graphics Direct3D/i, 'gen-12lp'],
    [/UHD Graphics 6\d\d/i, 'gen-9'],
    [/Radeon\(TM\) 7[0-9]{2}M/i, 'rdna-3'],
    [/Radeon RX 6/i, 'rdna-2'],
    [/Radeon/i, 'gcn-5'],
    [/Apple M/i, 'metal-3']
  ];

  function forced(G, family) {
    var text = typeof G.gpu === 'string' ? G.gpu : '';
    var m = /^ANGLE \(([^,()]+), (.+)\)$/.exec(text);
    if (!m) return null;
    var maker = m[1].trim();
    var kind = /nvidia/i.test(maker) ? 'nvidia' : /intel/i.test(maker) ? 'intel' : /apple/i.test(maker) ? 'apple' : /amd|ati/i.test(maker) ? 'amd' : '';
    if (!kind) return null;
    var arch = '';
    for (var i = 0; i < ARCHS.length; i++) {
      if (ARCHS[i][0].test(m[2])) { arch = ARCHS[i][1]; break; }
    }
    var prof = family === 'mac' ? 'metal'
      : family === 'linux' && /Mesa/.test(m[2]) ? (kind === 'amd' ? 'mesaAmd' : 'mesaIntel')
      : kind === 'nvidia' ? 'nv' : kind === 'amd' ? 'amd' : kind === 'apple' ? 'metal' : 'intel';
    return ['Google Inc. (' + maker + ')', text, kind, arch, prof];
  }

  function gpuOf(G) {
    var p = G.platform || '';
    var family = /^Win/.test(p) ? 'windows' : /^Mac/.test(p) ? 'mac' : /^Linux x86/.test(p) ? 'linux' : '';
    var list = GPUS[family];
    if (!list) return null;
    var seed = typeof G.seed === 'number' ? String(G.seed) : [G.platform, G.name].join('|');
    var pick = forced(G, family) || list[K.hash(seed + '|gpu') % list.length];
    var prof = PROFILES[pick[4]];
    var hidden = Object.create(null);
    HIDDEN[family].forEach(function (n) { hidden[n.toLowerCase()] = 1; });
    return {
      vendor: pick[0], renderer: pick[1], hidden: hidden,
      info: { vendor: pick[2], architecture: pick[3], device: '', description: '' },
      gl: Object.assign({}, COMMON, prof.gl),
      gl2: Object.assign({}, COMMON, COMMON2, prof.gl, prof.gl2)
    };
  }

  K.parts.push(function glPart(win, k, G) {
    var gpu = gpuOf(G);
    if (!gpu) return;
    adapterPart(win, k, gpu);
    [win.WebGLRenderingContext, win.WebGL2RenderingContext].forEach(function (GL, i) {
      if (GL && GL.prototype) contextPart(win, k, gpu, GL.prototype, i === 1 ? gpu.gl2 : gpu.gl);
    });
    precisionPart(win, k);
  });

  function adapterPart(win, k, gpu) {
    var I = win.GPUAdapterInfo && win.GPUAdapterInfo.prototype;
    if (I) Object.keys(gpu.info).forEach(function (key) { k.value(I, key, gpu.info[key]); });
    var A = win.GPUAdapter && win.GPUAdapter.prototype;
    if (A && Object.getOwnPropertyDescriptor(A, 'isFallbackAdapter')) k.value(A, 'isFallbackAdapter', false);
  }

  function seen(gpu, name) {
    return gpu.hidden[String(name).replace(/^(?:WEBKIT_|MOZ_)/i, '').toLowerCase()] !== 1;
  }

  function contextPart(win, k, gpu, P, table) {
    function typed(name, list) {
      return name === DIMS ? new win.Int32Array(list) : new win.Float32Array(list);
    }
    k.method(P, 'getParameter', function (orig) {
      return function (name) {
        var real = orig.apply(this, arguments);
        if (name === VENDOR || name === RENDERER) {
          return typeof real === 'string' ? (name === VENDOR ? gpu.vendor : gpu.renderer) : real;
        }
        if (real === null || real === undefined || !Object.prototype.hasOwnProperty.call(table, name)) return real;
        var wanted = table[name];
        return Array.isArray(wanted) ? typed(name, wanted) : wanted;
      };
    });
    k.method(P, 'getSupportedExtensions', function (orig) {
      return function () {
        var real = orig.apply(this, arguments);
        if (!real || typeof real.filter !== 'function') return real;
        return k.list(real.filter(function (name) { return seen(gpu, name); }));
      };
    });
    k.method(P, 'getExtension', function (orig) {
      return function (name) {
        var real = orig.apply(this, arguments);
        return real && !seen(gpu, name) ? null : real;
      };
    });
  }

  function precisionPart(win, k) {
    var F = win.WebGLShaderPrecisionFormat && win.WebGLShaderPrecisionFormat.prototype;
    var GL = [win.WebGLRenderingContext, win.WebGL2RenderingContext];
    if (!F) return;
    var forced = new WeakMap();
    function claim(type) {
      if (FLOAT.indexOf(type) >= 0) return { rangeMin: 127, rangeMax: 127, precision: 23 };
      return INT.indexOf(type) >= 0 ? { rangeMin: 31, rangeMax: 30, precision: 0 } : null;
    }
    GL.forEach(function (C) {
      k.method(C && C.prototype, 'getShaderPrecisionFormat', function (orig) {
        return function (shader, type) {
          var real = orig.apply(this, arguments);
          var want = claim(type);
          if (real && want) forced.set(real, want);
          return real;
        };
      });
    });
    ['rangeMin', 'rangeMax', 'precision'].forEach(function (key) {
      k.getter(F, key, function (orig) {
        return function () {
          var real = orig.call(this);
          var want = forced.get(this);
          return want ? want[key] : real;
        };
      });
    });
  }
})();
