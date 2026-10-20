/**
 * content-migrador.js — content script na página do Migrador (localhost / *.vercel.app).
 *
 * <p>É a ponte entre a página /velo e a extensão:
 *   • avisa a página que a extensão está instalada;
 *   • recebe da página o pedido de "conectar" e manda o background abrir o VELO;
 *   • recebe do background o progresso e os dados capturados e os entrega à página
 *     por window.postMessage (mesma origem).
 */
(function () {
  "use strict";
  var ORIGIN = window.location.origin;

  function paraPagina(msg) { window.postMessage(Object.assign({ __veloExt: true }, msg), ORIGIN); }

  // 1) Anuncia presença para a página (ela troca o texto de "instale a extensão").
  function anunciar() { paraPagina({ tipo: "presente" }); }
  anunciar();
  document.addEventListener("DOMContentLoaded", anunciar);

  // 2) Página → extensão: pedido de conectar.
  window.addEventListener("message", function (ev) {
    if (ev.source !== window || ev.origin !== ORIGIN) return;
    var d = ev.data;
    if (!d || d.__veloPage !== true) return;
    if (d.tipo === "ping") { anunciar(); return; }
    if (d.tipo === "conectar") {
      chrome.runtime.sendMessage({ tipo: "abrirVelo" });
    }
  });

  // 3) Background → página: progresso, dados, erro.
  chrome.runtime.onMessage.addListener(function (m) {
    if (!m || m.tipo !== "paraMigrador") return;
    if (m.evento === "log")   paraPagina({ tipo: "log", msg: m.msg });
    if (m.evento === "dados") paraPagina({ tipo: "dados", payload: m.payload });
    if (m.evento === "erro")  paraPagina({ tipo: "erro", msg: m.msg });
  });
})();
