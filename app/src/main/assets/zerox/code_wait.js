(function () {
  var NAMED = /otp|one.?time|2fa|mfa|totp|verif|sms.?code|security.?code/i;

  function shown(el) {
    var box = el.getBoundingClientRect();
    return box.width > 0 && box.height > 0 && getComputedStyle(el).visibility !== 'hidden' && !el.disabled;
  }

  function wantsCode(el) {
    if (el.getAttribute('autocomplete') === 'one-time-code') return true;
    if (/^(password|hidden|submit|button|checkbox|radio|search|email)$/.test(el.type)) return false;
    var label = [el.name, el.id, el.getAttribute('aria-label'), el.placeholder].join(' ');
    return NAMED.test(label);
  }

  return Array.prototype.some.call(document.querySelectorAll('input'), function (el) {
    return wantsCode(el) && shown(el);
  });
})()
