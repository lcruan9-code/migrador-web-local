---
name: reference-lc-os-impressao
description: "Como o LC ERP imprime a OS — nome de relatório fixo no PI.jar e bobina por ESC/POS, não por Jasper"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 7782abb8-6563-4884-81fa-65996ffc8bcb
  modified: 2026-09-16T18:35:41.076Z
---

`Os.OsImpressao.imprimir()` (dentro do `PI.jar`) escolhe o caminho pelo campo `tipo`:

- **`tipo = "A4"`** → `impressaoA4(id)`, que preenche **`\rel\OS_COMPROVANTE.jasper`** com os parâmetros `sistema`, `url_logo`, `url_sub`, `id_os` e `campo_1..campo_10` (os rótulos do objeto, lidos de `config.os_objeto_nome1..10`, `varchar(20)`).
- **`tipo = "BOBINA"`** → ramifica pelo `modelo` (Daruma DR700L, Epson TM-20, BEMA MP-4200 TH, BEMA MP-2500 TH, Elgin 9, Control iD, `80mm Grafica`, `58mm Grafica`) e imprime **texto cru ESC/POS** montado com `StringBuilder` e `Util.Funcoes.centralizarTexto()`. **Nunca passa pelo Jasper.**

O caminho `\rel\OS_COMPROVANTE.jasper` está **hardcoded** em dois lugares — `OsImpressao.impressaoA4()` e `Retaguarda.RetaguardaImpressao` (a janela de pré-visualização). **Não existe configuração apontando para nome de relatório.** Consequência prática: um `.jasper` novo com outro nome fica inerte; para trocar o formato da OS é preciso substituir o próprio `OS_COMPROVANTE`, ou alterar o `PI.jar` (cujo fonte não está na máquina).

Para inspecionar isso: extrair o `PI.jar` com `jar xf` e usar `javap -p -c Os/OsImpressao.class`. Os nomes de arquivo aparecem como `ldc // String \rel\OS_COMPROVANTE.jasper`.

Em 2026-09-16 o `OS_COMPROVANTE` (e os 3 subrelatórios) foram convertidos para bobina 80mm justamente por isso — detalhes em `C:\LC sistemas - relatorio\rel\_backup\OS_COMPROVANTE_BOBINA80_ALTERACAO.md`, e o conjunto A4 ficou em `_backup\A4_OS\` (são 4 arquivos, não 1: os subrelatórios são chamados por nome fixo).

Ver também [[reference-lc-jasper-relatorios]].
