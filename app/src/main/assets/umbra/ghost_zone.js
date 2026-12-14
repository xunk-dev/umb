(function ghostZone() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostZone);

  var DAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  var MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  var SETTERS = [['setFullYear', 'setUTCFullYear'], ['setMonth', 'setUTCMonth'], ['setDate', 'setUTCDate'],
    ['setHours', 'setUTCHours'], ['setMinutes', 'setUTCMinutes'], ['setSeconds', 'setUTCSeconds'], ['setMilliseconds', 'setUTCMilliseconds']];
  var GETTERS = [['getFullYear', 'getUTCFullYear'], ['getMonth', 'getUTCMonth'], ['getDate', 'getUTCDate'], ['getDay', 'getUTCDay'],
    ['getHours', 'getUTCHours'], ['getMinutes', 'getUTCMinutes'], ['getSeconds', 'getUTCSeconds'], ['getMilliseconds', 'getUTCMilliseconds'],
    ['getYear', null]];
  var NAMED = /Z\s*$|[+-]\d\d:?\d\d\b|\b(GMT|UTC|UT)\b|\b[ECMP][SD]T\b/i;
  var DATE_ONLY = /^\s*[+-]?\d{4,6}(-\d\d(-\d\d)?)?\s*$/;

  function pad(n, size) {
    var s = String(n);
    while (s.length < (size || 2)) s = '0' + s;
    return s;
  }

  K.parts.push(function zonePart(win, k, G) {
    if (!G.zone || !win.Date || !win.Intl) return;
    var D = win.Date;
    var DP = D.prototype;
    var getTime = DP.getTime;
    var setTime = DP.setTime;
    var realOffset = DP.getTimezoneOffset;
    var nativeParse = D.parse;
    var UTC = D.UTC;
    var fields = new win.Intl.DateTimeFormat('en-US', { timeZone: G.zone, hourCycle: 'h23', year: 'numeric', month: 'numeric', day: 'numeric', hour: 'numeric', minute: 'numeric', second: 'numeric', era: 'short' });
    var names = new win.Intl.DateTimeFormat('en-US', { timeZone: G.zone, timeZoneName: 'long' });

    function offset(ms) {
      var o = {};
      fields.formatToParts(ms).forEach(function (p) { o[p.type] = p.value; });
      var year = o.era === 'BC' || o.era === 'B' ? 1 - Number(o.year) : Number(o.year);
      var asUtc = UTC(2000, Number(o.month) - 1, Number(o.day), Number(o.hour), Number(o.minute), Number(o.second));
      var probe = new D(asUtc);
      DP.setUTCFullYear.call(probe, year);
      return Math.round((getTime.call(probe) - Math.floor(ms / 1000) * 1000) / 60000);
    }

    function wallOf(date) {
      var ms = getTime.call(date);
      if (ms !== ms) return null;
      var off = offset(ms);
      return { ms: ms, off: off, at: new D(ms + off * 60000) };
    }

    function fromWall(wall) {
      if (wall !== wall) return NaN;
      var guess = wall - offset(wall) * 60000;
      return wall - offset(guess) * 60000;
    }

    k.method(DP, 'getTimezoneOffset', function () {
      return function () { var s = wallOf(this); return s ? -s.off : NaN; };
    });
    GETTERS.forEach(function (pair) {
      var utc = pair[1] ? DP[pair[1]] : null;
      k.method(DP, pair[0], function () {
        return function () {
          var s = wallOf(this);
          if (!s) return NaN;
          return utc ? utc.call(s.at) : DP.getUTCFullYear.call(s.at) - 1900;
        };
      });
    });
    SETTERS.forEach(function (pair) {
      var utc = DP[pair[1]];
      k.method(DP, pair[0], function () {
        return function () {
          var ms = getTime.call(this);
          if (ms !== ms && pair[0] !== 'setFullYear') return NaN;
          var base = ms !== ms ? 0 : ms;
          var wall = new D(base + offset(base) * 60000);
          utc.apply(wall, arguments);
          return setTime.call(this, fromWall(getTime.call(wall)));
        };
      });
    });

    function label(off) {
      var a = Math.abs(off);
      return 'GMT' + (off < 0 ? '-' : '+') + pad(Math.floor(a / 60)) + pad(a % 60);
    }
    function stamp(date) {
      var s = wallOf(date);
      if (!s) return null;
      var t = s.at;
      var long = names.formatToParts(s.ms).filter(function (p) { return p.type === 'timeZoneName'; })[0];
      var y = DP.getUTCFullYear.call(t);
      return {
        day: DAYS[DP.getUTCDay.call(t)] + ' ' + MONTHS[DP.getUTCMonth.call(t)] + ' ' + pad(DP.getUTCDate.call(t)) + ' ' + (y < 0 ? '-' + pad(-y, 6) : pad(y, 4)),
        time: pad(DP.getUTCHours.call(t)) + ':' + pad(DP.getUTCMinutes.call(t)) + ':' + pad(DP.getUTCSeconds.call(t)) + ' ' + label(s.off) + ' (' + (long ? long.value : G.zone) + ')'
      };
    }
    k.method(DP, 'toString', function () { return function () { var s = stamp(this); return s ? s.day + ' ' + s.time : 'Invalid Date'; }; });
    k.method(DP, 'toDateString', function () { return function () { var s = stamp(this); return s ? s.day : 'Invalid Date'; }; });
    k.method(DP, 'toTimeString', function () { return function () { var s = stamp(this); return s ? s.time : 'Invalid Date'; }; });

    function parseLocal(text) {
      var ms = nativeParse.call(D, text);
      if (ms !== ms) return NaN;
      var s = String(text);
      if (NAMED.test(s) || DATE_ONLY.test(s)) return ms;
      var real = realOffset.call(new D(ms));
      return fromWall(ms - real * 60000);
    }

    var now = win.Temporal && win.Temporal.Now;
    k.method(now, 'timeZoneId', function () { return function () { return G.zone; }; });
    ['plainDateTimeISO', 'plainDateISO', 'plainTimeISO', 'zonedDateTimeISO'].forEach(function (key) {
      k.method(now, key, function (orig) {
        return function (zone) { return orig.call(this, zone === undefined ? G.zone : zone); };
      });
    });

    k.getter(win.Document && win.Document.prototype, 'lastModified', function (orig) {
      return function () {
        var text = orig.call(this);
        var s = wallOf(new D(nativeParse.call(D, text)));
        if (!s) return text;
        var t = s.at;
        return pad(DP.getUTCMonth.call(t) + 1) + '/' + pad(DP.getUTCDate.call(t)) + '/' + pad(DP.getUTCFullYear.call(t), 4) + ' ' +
          pad(DP.getUTCHours.call(t)) + ':' + pad(DP.getUTCMinutes.call(t)) + ':' + pad(DP.getUTCSeconds.call(t));
      };
    });

    var Fake = k.ctor(D, function (args, target) {
      if (!target) return DP.toString.call(new D());
      if (args.length >= 2) {
        var wall = UTC.apply(D, args);
        return Reflect.construct(D, [fromWall(wall)], target);
      }
      if (args.length === 1 && typeof args[0] === 'string') return Reflect.construct(D, [parseLocal(args[0])], target);
      return Reflect.construct(D, Array.prototype.slice.call(args), target);
    });
    k.method(Fake, 'parse', function () {
      return function (text) { return parseLocal(String(text)); };
    });
    k.global(win, 'Date', Fake);
  });
})();
