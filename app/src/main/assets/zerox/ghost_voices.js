(function ghostVoices() {
  'use strict';
  var K = self.__mxGhostKit;
  if (!K) return;
  K.files.push(ghostVoices);

  var GOOGLE = [
    ['Google US English', 'en-US'], ['Google UK English Female', 'en-GB'], ['Google UK English Male', 'en-GB'],
    ['Google espa\u00f1ol', 'es-ES'], ['Google espa\u00f1ol de Estados Unidos', 'es-US'], ['Google fran\u00e7ais', 'fr-FR'],
    ['Google Deutsch', 'de-DE'], ['Google italiano', 'it-IT'], ['Google Nederlands', 'nl-NL'], ['Google polski', 'pl-PL'],
    ['Google portugu\u00eas do Brasil', 'pt-BR'], ['Google \u0440\u0443\u0441\u0441\u043a\u0438\u0439', 'ru-RU'],
    ['Google \u65e5\u672c\u8a9e', 'ja-JP'], ['Google \ud55c\uad6d\uc758', 'ko-KR'],
    ['Google \u666e\u901a\u8bdd\uff08\u4e2d\u56fd\u5927\u9646\uff09', 'zh-CN'], ['Google \u0939\u093f\u0928\u094d\u0926\u0940', 'hi-IN'],
    ['Google Bahasa Indonesia', 'id-ID']
  ];
  var LOCAL = {
    windows: [['Microsoft David - English (United States)', 'en-US'], ['Microsoft Zira - English (United States)', 'en-US'], ['Microsoft Mark - English (United States)', 'en-US']],
    mac: [['Alex', 'en-US'], ['Samantha', 'en-US'], ['Daniel', 'en-GB'], ['Victoria', 'en-US']],
    linux: []
  };

  K.parts.push(function voicesPart(win, k, G) {
    var fam = k.family(G.platform);
    var local = LOCAL[fam];
    if (!local || !win.document || !win.SpeechSynthesis || !win.SpeechSynthesisVoice) return;
    var VP = win.SpeechSynthesisVoice.prototype;
    var facts = new WeakMap();
    var rows = local.map(function (r) { return [r[0], r[1], true]; }).concat(GOOGLE.map(function (r) { return [r[0], r[1], false]; }));
    var voices = rows.map(function (row, i) {
      var voice = win.Object.create(VP);
      facts.set(voice, { voiceURI: row[0], name: row[0], lang: row[1], localService: row[2], default: i === 0 });
      return voice;
    });

    ['voiceURI', 'name', 'lang', 'localService', 'default'].forEach(function (key) {
      k.getter(VP, key, function (orig) {
        return function () {
          var fake = facts.get(this);
          return fake ? fake[key] : orig.call(this);
        };
      });
    });

    k.method(win.SpeechSynthesis.prototype, 'getVoices', function (orig) {
      return function () { orig.apply(this, arguments); return k.list(voices); };
    });

    var U = win.SpeechSynthesisUtterance && win.SpeechSynthesisUtterance.prototype;
    var chosen = new WeakMap();
    k.setter(U, 'voice', function (orig) {
      return function (value) {
        if (value && facts.has(value)) {
          chosen.set(this, value);
          return orig.call(this, null);
        }
        chosen.delete(this);
        return orig.call(this, value);
      };
    });
    k.getter(U, 'voice', function (orig) {
      return function () { var real = orig.call(this); return chosen.get(this) || real; };
    });
  });
})();
