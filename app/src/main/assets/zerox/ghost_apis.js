(function ghostApis() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostApis);

  var own = Object.getOwnPropertyDescriptor;

  function wanted(win, k, G) {
    var fam = k.family(G.platform);
    if (!fam || fam === 'android' || !win.isSecureContext || !win.EventTarget) return false;
    return !!win.document || !!win.DedicatedWorkerGlobalScope;
  }

  function plain(error) {
    try { error.stack = error.name + ': ' + error.message; } catch (e) {}
    return error;
  }

  function declare(win, k, name, parent, impl, length) {
    var holder = { [name]: function () {
      try { return impl.call(this, arguments, new.target); } catch (e) { throw K.mask(e); }
    } };
    var fn = holder[name];
    var proto = win.Object.create(parent ? parent.prototype : win.Object.prototype);
    Object.defineProperty(fn, 'length', { value: length || 0 });
    Object.defineProperty(fn, 'prototype', { value: proto, writable: false, enumerable: false, configurable: false });
    Object.defineProperty(proto, 'constructor', { value: fn, writable: true, enumerable: false, configurable: true });
    Object.defineProperty(proto, win.Symbol.toStringTag, { value: name, writable: false, enumerable: false, configurable: true });
    k.note(fn, name, parent || undefined);
    Object.defineProperty(win, name, { value: fn, writable: true, enumerable: false, configurable: true });
    return fn;
  }

  function illegal(win, name) {
    return function () { throw new win.TypeError("Failed to construct '" + name + "': Illegal constructor"); };
  }

  function operation(k, proto, name, length, impl) {
    var holder = { [name]() { try { return impl.apply(this, arguments); } catch (e) { throw K.mask(e); } } };
    var fn = k.note(holder[name], name);
    Object.defineProperty(fn, 'length', { value: length });
    Object.defineProperty(proto, name, { value: fn, writable: true, enumerable: true, configurable: true });
  }

  function accessor(k, holderObj, name, get, set) {
    var g = k.note(own({ get [name]() { try { return get.call(this); } catch (e) { throw K.mask(e); } } }, name).get, 'get ' + name);
    var s;
    if (set) s = k.note(own({ set [name](v) { try { set.call(this, v); } catch (e) { throw K.mask(e); } } }, name).set, 'set ' + name);
    Object.defineProperty(holderObj, name, { get: g, set: s, enumerable: true, configurable: true });
  }

  K.parts.push(function pressurePart(win, k, G) {
    if (win.PressureObserver || !wanted(win, k, G)) return;
    var made = new WeakSet();
    var PO = declare(win, k, 'PressureObserver', null, function (args, target) {
      if (!target) throw new win.TypeError("Failed to construct 'PressureObserver': Please use the 'new' operator, this DOM object constructor cannot be called as a function.");
      if (typeof args[0] !== 'function') throw new win.TypeError("Failed to construct 'PressureObserver': The callback provided as parameter 1 is not a function.");
      var self = win.Object.create(target.prototype);
      made.add(self);
      return self;
    }, 1);
    function check(self) { if (!made.has(self)) throw new win.TypeError('Illegal invocation'); }
    function refuse(error) { return win.Promise.reject(plain(error)); }
    var P = PO.prototype;
    operation(k, P, 'observe', 1, function (source) {
      check(this);
      if (!arguments.length) return refuse(new win.TypeError("Failed to execute 'observe' on 'PressureObserver': 1 argument required, but only 0 present."));
      if (String(source) !== 'cpu') return refuse(new win.TypeError("Failed to execute 'observe' on 'PressureObserver': The provided value '" + String(source) + "' is not a valid enum value of type PressureSource."));
      return refuse(new win.DOMException('Not available on this platform.', 'NotSupportedError'));
    });
    operation(k, P, 'unobserve', 1, function () { check(this); });
    operation(k, P, 'disconnect', 0, function () { check(this); });
    operation(k, P, 'takeRecords', 0, function () { check(this); return k.list([]); });
    accessor(k, PO, 'knownSources', function () { return Object.freeze(k.list(['cpu'])); });
    var REC = declare(win, k, 'PressureRecord', null, illegal(win, 'PressureRecord'), 0);
    ['source', 'state', 'time'].forEach(function (key) {
      accessor(k, REC.prototype, key, function () { throw new win.TypeError('Illegal invocation'); });
    });
    operation(k, REC.prototype, 'toJSON', 0, function () { throw new win.TypeError('Illegal invocation'); });
  });

  K.parts.push(function hidPart(win, k, G) {
    var NP = (win.Navigator || win.WorkerNavigator || {}).prototype;
    if (!NP || win.HID || own(NP, 'hid') || !wanted(win, k, G)) return;
    var HID = declare(win, k, 'HID', win.EventTarget, illegal(win, 'HID'), 0);
    declare(win, k, 'HIDDevice', win.EventTarget, illegal(win, 'HIDDevice'), 0);
    if (win.Event) {
      declare(win, k, 'HIDConnectionEvent', win.Event, illegal(win, 'HIDConnectionEvent'), 0);
      declare(win, k, 'HIDInputReportEvent', win.Event, illegal(win, 'HIDInputReportEvent'), 0);
    }
    var hid = new win.EventTarget();
    win.Object.setPrototypeOf(hid, HID.prototype);
    function check(self) { if (self !== hid) throw new win.TypeError('Illegal invocation'); }
    function refuse(error) { return win.Promise.reject(plain(error)); }
    operation(k, HID.prototype, 'getDevices', 0, function () {
      check(this);
      return win.Promise.resolve(k.list([]));
    });
    operation(k, HID.prototype, 'requestDevice', 1, function () {
      check(this);
      if (!arguments.length) return refuse(new win.TypeError("Failed to execute 'requestDevice' on 'HID': 1 argument required, but only 0 present."));
      var activation = win.navigator && win.navigator.userActivation;
      if (!activation || !activation.isActive) return refuse(new win.DOMException('Must be handling a user gesture to show a permission request.', 'SecurityError'));
      return refuse(new win.DOMException('No device selected.', 'NotFoundError'));
    });
    var handlers = { connect: null, disconnect: null };
    ['connect', 'disconnect'].forEach(function (type) {
      accessor(k, HID.prototype, 'on' + type, function () { check(this); return handlers[type]; }, function (fn) {
        check(this);
        handlers[type] = typeof fn === 'function' || (fn && typeof fn === 'object') ? fn : null;
      });
    });
    accessor(k, NP, 'hid', function () { return hid; });
  });
})();
