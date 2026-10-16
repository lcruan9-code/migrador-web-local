---
name: reference_a14_device_teste
description: Galaxy A14 5G (SM-A146M) como device de teste via scrcpy/ADB — tela parcialmente quebrada e a armadilha que derruba o acesso
metadata: 
  node_type: memory
  type: reference
  originSessionId: b71a6d4a-8f2f-45d0-98c9-51814c4448a9
  modified: 2026-09-15T17:54:23.059Z
---

Galaxy A14 5G, `SM-A146M`, serial `RXCW40BTJ1Y`, Android 15, tela 1080x2408. Usado como aparelho de teste pelo PC. **Metade inferior da tela não é visível** (o teclado numérico do lockscreen cai justamente nessa área); a parte de cima é legível e o toque funciona na tela inteira.

Ferramenta: `D:\scrcpy-win32-v3.3.1\` (scrcpy 3.3.1 + adb 36.0.0).

## Diagnóstico de "adb devices vazio"

`adb devices` vazio **não** significa cabo/driver ruim. Diagnosticar pelo USB do Windows:

```
Get-PnpDevice -PresentOnly | Where-Object { $_.InstanceId -like "*VID_04E8*" }
```

No Samsung a interface ADB é uma **filha** do dispositivo composto (`VID_04E8&PID_XXXX&ADB`), e só existe quando a Depuração USB está ligada. O modo USB não controla isso:
- `PID_6863` = Ancoragem/RNDIS · `PID_686C` = MIDI · `PID_6860` = MTP
- Trocar entre esses modos **não** liga o ADB — é o toggle `Opções do desenvolvedor → Depuração USB`.

## A armadilha (custou o acesso nesta sessão)

`adb tcpip 5555` **reinicia o adbd**, e `Revogar autorizações de depuração USB` **desliga o modo tcpip**. Fazer qualquer um dos dois enquanto o scrcpy é a única forma de enxergar a tela derruba o espelhamento; fazer os dois com o cabo fora deixa o aparelho inalcançável por USB *e* por rede ao mesmo tempo.

**Ordem correta:** cabo plugado → autorizar **marcando "Sempre permitir neste computador"** → subir scrcpy → testar a persistência desplugando/replugando o cabo (tem que voltar `device` sem prompt) → só então mexer em Wi-Fi, com o cabo plugado como rede de segurança.

Sem o "Sempre permitir" marcado, a chave não vai para `/data/misc/adb/adb_keys` e toda reinicialização do daemon exige reautorizar na tela. Não dá para verificar o arquivo sem root (`Permission denied`) — o teste válido é funcional: replugar e ver se volta sozinho.

## Reboot = BFU

Depois de reiniciar, `/data` fica criptografado até o primeiro desbloqueio: o ADB tende a subir `unauthorized`, o diálogo de autorização não aparece sobre o lockscreen, e o Android **recusa digital** (o leitor lateral só volta após o primeiro PIN). Com a metade de baixo da tela morta, a saída é **teclado USB por adaptador OTG** — o lockscreen aceita teclado físico, digita o PIN às cegas. Mouse OTG não resolve (ainda exigiria ver onde clicar).

## Configs de device de teste já aplicadas

`verifier_verify_adb_installs=0`, `package_verifier_enable=0`, animações `0.0`, `stay_on_while_plugged_in=7`, `screen_off_timeout=1800000`, `adb_wifi_enabled=1`. Bootloader bloqueado (`flash.locked=1`, `warranty_bit=0`, build `user`) — sem root. Desbloquear bootloader em Samsung = factory reset + Knox queimado de forma irreversível; desnecessário para testar apps próprios.

Relacionado: [[reference_canhoto_toolchain_local]]
