/**
 * content-velo.js — content script em *.velosistema.com.br.
 *
 * <p>Roda em TODA página do VELO, mas só age quando a aba foi aberta pelo fluxo do
 * Migrador (o background confirma). Nesse caso injeta o inject.js no contexto da
 * página (content scripts ficam num mundo isolado e não enxergam o fetch do app)
 * e repassa as mensagens do inject.js para o background, que leva ao Migrador.
 */
(function () {
  "use strict";

  // Pergunta ao background se esta aba é a do fluxo (aberta pelo Migrador).
  chrome.runtime.sendMessage({ tipo: "ehAbaFluxo" }, function (resp) {
    if (chrome.runtime.lastError || !resp || !resp.fluxo) return; // visita normal do VELO: não faz nada
    injetar();
  });

  function injetar() {
    // Repassa as mensagens do inject.js (mundo da página) para o background.
    window.addEventListener("message", function (ev) {
      if (ev.source !== window) return;
      var d = ev.data;
      if (!d || !d.__veloInject) return;
      chrome.runtime.sendMessage({ tipo: "doInject", evento: d.__veloInject, msg: d.msg, payload: d.payload });
    });

    // Injeta o capturador no contexto da página.
    var s = document.createElement("script");
    s.src = chrome.runtime.getURL("inject.js");
    s.onload = function () { this.remove(); };
    (document.head || document.documentElement).appendChild(s);
  }
})();
