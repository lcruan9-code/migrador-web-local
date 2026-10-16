---
name: project-lc-tributacao-exportacao
description: "LC_TRIBUTACAO_EXPORTACAO — build separado só-exportação do LC_TRIBUTACAO, p/ o suporte"
metadata: 
  node_type: memory
  type: project
  originSessionId: a4437b64-90e2-4345-b617-aa5565590238
  modified: 2026-10-07T19:49:13.651Z
---

**LC_TRIBUTACAO_EXPORTACAO** é uma **build separada** (projeto NetBeans próprio) do LC_TRIBUTACAO, criada em jul/2026 para o **suporte** usar no cliente: só exporta a planilha `CLASSIFICAO DE TRIBUTOS.xlsx`, **não importa** (a importação o Ruan faz na versão completa).

- Pasta: `C:\PROJETOS\Ruan\NETBENAS - COWORK\LC_TRIBUTACAO_EXPORTACAO` (irmã da original; a original fica **intocada**).
- Feito por cópia do projeto + reescrita só do `view/TelaInicial.java` como **janela enxuta programática** (cabeçalho/logo + log + `progressBarValor` + botão Exportar), sem `.form` (deletado). Empacota ~685×441 → cabe em 1024×768 e qualquer resolução (resolve a dor de tela do suporte).
- A classe `TelaInicial` mantém os campos/métodos estáticos que os serviços referenciam (`progressBarValor`, `progressBarDescricao`, `painelEtapas`, `getLog`, `etapa`, `etapasConcluir`) só para compilar; `progressBarDescricao`/`painelEtapas` ficam instanciados mas não exibidos.
- `main.class` continua `lc_tributacao.view.TelaInicial`. `project.properties`/`project.xml`: nome e `dist.jar` = `LC_TRIBUTACAO_EXPORTACAO.jar`. `Iniciar.bat` usa `-Xmx1024m` (export é streaming/SXSSF, roda até em Java 32-bit).
- **Distribuição como .exe:** `launch4j.xml` (na raiz) gera `dist\Tributacao.exe` embutindo o `-completo.jar` e o `icone.ico`. O `.exe` aponta o JRE para `C:\LC sistemas - Softhouse\java` (Java 8 32-bit que o LC ERP já instala em todo cliente; fallback pro Java do sistema via minVersion 1.8.0). Conexão vem do `rede.txt` que DEVE estar na MESMA pasta do `.exe` (senão erro NumberFormatException "null" na porta). Ícone da barra de título escondido via `UIManager.put("TitlePane.showIcon", false)` — barra de tarefas/.exe mantêm o ícone. Verificado: o java do LC roda o app e grava .xlsx.
- **Export NCM/CEST/ORIGEM (out/2026):** passaram a vir do CADASTRO DO PRODUTO (`p.id_ncm`→ncm, `p.id_cest`→cest, `p.origem_produto`), não mais do grupo de tributação. (Import criar grupo + atualizar produto a partir disso = passo futuro.)
- **Deploy do exe (site + GitHub):** o exe é distribuído como GitHub **Release** no repo `lcruan9-code/onboarding-tributacao` (clonado em `C:\PROJETOS\onboarding-tributacao`; site estático index.html na **Vercel**). O link de download é o PERMALINK `releases/latest/download/Tributacao.exe` — então para atualizar basta **publicar uma release nova** (o asset DEVE se chamar `Tributacao.exe`); não precisa editar HTML nem redeployar. Gerar o exe headless: build do completo.jar (javac+jar, embute dist/lib) e `"C:\Program Files (x86)\Launch4j\launch4jc.exe" launch4j.xml`. Última: **v1.1.0**. Código do app em `lcruan9-code/LC_TRIBUTACAO` (master).
- **Pendência conhecida:** o código de importação (ProdutoDao, ProdutoImportExcelService, BancoDadosService) ainda está fisicamente no JAR, só sem botão (inalcançável). Se quiser JAR realmente enxuto, deletar essas classes + membros estáticos ligados a elas.
- Build: abrir o projeto no NetBeans → Clean & Build (F6) → `dist/LC_TRIBUTACAO_EXPORTACAO.jar`. Correções de import (POI/DataFormatter, [[reference_poi_dataformatter]]) foram herdadas na cópia mas não afetam o export.
- **JAR único (fat jar):** `build.xml` tem alvo `-post-jar` que embute TODAS as libs e gera `dist/LC_TRIBUTACAO_EXPORTACAO-completo.jar` (1 arquivo, sem pasta lib). Descompacta dist.jar + dist/lib/*.jar, remove assinaturas/module-info, re-empacota com Main-Class. Testado: carrega tudo e grava .xlsx via SXSSF. É esse `-completo.jar` que vai pro suporte.
- **Ícone:** `icone.png` (de C:\Users\ruanl\Downloads\icone.png, 1152x919 não-quadrada) copiado p/ `src/lc_tributacao/imagem/` nos DOIS projetos; `setIconImage` na TelaInicial de ambos.
- **Coluna ATIVO** (jul/2026, nos DOIS projetos): entidade Produto ganhou `Integer ativo`; export adiciona coluna `ATIVO` como ÚLTIMA (índice 30, após SANEADO), query `IFNULL(p.ativo,1) AS ATIVO` (origem 0/1) mas EXIBE "Sim"/"Não" (1/null→Sim, 0→Não). Import é SÓ INFORMATIVO — não lê ATIVO; tolera planilhas com ou sem a coluna (lê por nome). Assumido nome de coluna `produto.ativo` na origem (confirmar por cliente).
