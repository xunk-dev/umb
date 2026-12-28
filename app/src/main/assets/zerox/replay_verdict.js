(function () {
  var R = window.__mxr;
  var T = R && R.tok;
  if (!T) return;

  var CHALLENGE = /captcha|are you human|challenge-platform|cf-chl|verify you are|otp.?required|two.?factor|2fa|verification code|proof.?of.?work|device approval|turnstile|hcaptcha/i;
  var LOGIN = /login|signin|sign-in|sso|\/auth/i;
  var STALE = /token|csrf|xsrf|nonce|expired/i;

  R.verdict = function (r, got, seen) {
    var s = got.res.status;
    var html = /html/i.test(seen.headers['content-type'] || '');
    var recJson = /^\s*[\[{]/.test(r.pv || '');
    if ((s >= 400 || (html && recJson)) && CHALLENGE.test(got.text)) return 'challenge';
    if (got.res.redirected) {
      try { if (LOGIN.test(new URL(got.res.url).pathname)) return 'session'; } catch (e) {}
    }
    if (html && recJson && /type=["']password/i.test(got.text)) return 'session';
    if (s === 429) return 'wait';
    if (/PersistedQueryNotFound/.test(got.text)) return 'persisted';
    if (s === 401 || s === 403 || s === 419 || s === 422 || s === 412 || s === 409 || (s === 400 && STALE.test(got.text))) return 'refresh';
    if (r.s && Math.floor(s / 100) !== Math.floor(r.s / 100)) return 'status';
    if (r.ex) return R.check.passes(r.ex, got.text, seen.json) ? 'ok' : 'rule';
    if (r.sk && seen.json && T.pick(seen.json, r.sk.p) !== String(r.sk.v)) return 'status';
    return 'ok';
  };

  R.retryAfter = function (res) {
    var raw = res.headers.get('retry-after');
    var sec = parseFloat(raw);
    if (!isFinite(sec)) {
      var at = Date.parse(raw);
      sec = isNaN(at) ? 1 : (at - Date.now()) / 1000;
    }
    return Math.min(30000, Math.max(0, sec * 1000));
  };
})();
