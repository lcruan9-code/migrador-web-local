/**
 * background.js — service worker (MV3). Roteia a conexão entre a aba do Migrador
 * e a aba do VELO.
 *
 * <p>Estado (qual aba é o Migrador, qual é o VELO do fluxo) vai em
 * chrome.storage.session porque o service worker pode ser reciclado enquanto o
 * cliente leva minutos digitando a senha.
 */

function getEstado() {
  return new Promise(function (resolve) {
    chrome.storage.session.get(["migradorTabId", "veloTabId"], function (r) { resolve(r || {}); });
  });
}
function setEstado(obj) {
  return new Promise(function (resolve) { chrome.storage.session.set(obj, resolve); });
}
function limpar() {
  return new Promise(function (resolve) { chrome.storage.session.remove(["migradorTabId", "veloTabId"], resolve); });
}

chrome.runtime.onMessage.addListener(function (msg, sender, sendResponse) {
  if (!msg || !msg.tipo) return;

  // Página do Migrador pediu para abrir o VELO.
  if (msg.tipo === "abrirVelo") {
    var migradorTabId = sender.tab && sender.tab.id;
    chrome.tabs.create({ url: "https://app.velosistema.com.br/" }, function (tab) {
      setEstado({ migradorTabId: migradorTabId, veloTabId: tab.id });
    });
    return;
  }

  // Content-script do VELO quer saber se esta aba é a do fluxo.
  if (msg.tipo === "ehAbaFluxo") {
    getEstado().then(function (e) {
      var id = sender.tab && sender.tab.id;
      sendResponse({ fluxo: id != null && id === e.veloTabId });
    });
    return true; // resposta assíncrona
  }

  // Eventos do inject.js (log / dados / erro) → leva ao Migrador.
  if (msg.tipo === "doInject") {
    getEstado().then(function (e) {
      if (e.migradorTabId == null) return;
      chrome.tabs.sendMessage(e.migradorTabId, { tipo: "paraMigrador", evento: msg.evento, msg: msg.msg, payload: msg.payload });
      if (msg.evento === "dados" || msg.evento === "erro") {
        // Fecha a aba do VELO e encerra o fluxo.
        if (e.veloTabId != null) { try { chrome.tabs.remove(e.veloTabId); } catch (x) {} }
        limpar();
      }
    });
    return;
  }
});
