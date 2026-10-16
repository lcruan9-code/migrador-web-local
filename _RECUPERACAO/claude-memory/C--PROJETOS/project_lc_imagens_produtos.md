---
name: project_lc_imagens_produtos
description: LC_IMAGENS_PRODUTOS — app Java Swing que enriquece a tabela produto com imagens (Open Food Facts + Google Images)
metadata: 
  node_type: memory
  type: project
  originSessionId: 09d86ac4-e697-4240-b474-77bba34c1c56
  modified: 2026-08-10T13:56:15.203Z
---

App **Java Swing standalone** (NetBeans, Java 1.8) que enriquece a tabela
`produto` do ERP LC (MySQL 5.5) com imagens. Visual baseado no **LC_TRIBUTACAO
NOVO** (`C:\PROJETOS\Ruan\NETBENAS - COWORK\LC_TRIBUTACAO`): FlatLaf (FlatLightLaf,
barra de título custom), cabeçalho roxo `(63,42,115)` + logo fundo escuro, botão
roxo borderless, duas progress bars. TelaInicial batch mostra os itens numa
**JTable** (ID/Produto/Status/Fotos) com **preview** ao clicar; tem **checkbox
"processar todo o banco (sem limite)"** e botão **Cancelar** (`service.cancelar()`).
Serviço desacoplado da UI via `ProcessamentoListener` (log/progresso/item).
Libs: `mysql-connector-5.1.36` + `flatlaf-3.4`. Tem `Iniciar.bat`.
(O `TelaConfig` do projeto de tributação é só um esboço vazio — não reaproveitado.)

**Local:** `C:\PROJETOS\Ruan\NetBeansProjects\PROJETOS-LC\LC_IMAGENS_PRODUTOS`
**Spec:** `docs/superpowers/specs/2026-07-16-lc-imagens-produtos-design.md`

Decisões-chave (2026-07-16):
- Coluna de código de barras real no LC = **`codigo_barras`** varchar(15).
  Fotos: `foto`/`foto2`/`foto3` varchar(120). **Sem** `imagem_processada` —
  campo `foto` vazio = pendente/não encontrado (produtos vazios são re-tentados).
- Diretório de imagens: `{user.dir}\imagens\produtos` (nome `{id}_{seq}.jpg`).
- Estratégia de fontes (revisada após teste do cliente — catálogo é FARMÁCIA):
  Google Images por GET simples está MORTO (exige JS; tbm=isch/udm=2/gbv=1 dão
  muro/vazio). UPCitemdb e Open Beauty/Products Facts não têm remédio BR. DDG dá 0.
  **Bing Images FUNCIONA sem chave** com cabeçalhos de navegador (UA + Accept +
  Accept-Language pt-BR + cookie mkt=pt-br), buscando pelo **nome limpo**
  (`NomeProdutoUtil`). ATENÇÃO: o polidor corta só CONTAINER/quantidade (CT, BL,
  FR, VD, AMB, X 30…), NUNCA formas/descritores — senão mutila a marca. Bug já
  corrigido: "PO" estava no corte e "LEITE PO CCGL 200MG" virava só "LEITE"
  (trazia Parmalat); agora mantém "LEITE PO CCGL 200MG" e acha o CCGL certo. Cascata (`SelecaoFontes`,
  só ativas) — **Open Food Facts (br.openfoodfacts.org) é a PRIMÁRIA** p/ TODOS
  com EAN: com barras → OpenFood→**Bing**→Cosmos→GoogleCS; sem barras →
  **Bing**→GoogleCS. Cosmos (token) e Google CS (key+cx) opcionais (auto-ativam
  via rede.txt); Google por último p/ poupar cota. (ClassificadorProduto virou
  só util testado, não é mais usado na cascata.)
- **Bing bot-detection é sensível a RITMO**: paralelizar as buscas (4 simultâneas
  sem pausa) fez o Bing bloquear e servir decoy (mulher aleatória p/ "detergente").
  Fix: `BingImagesFonte.aguardarVez()` serializa + espaça as buscas (900ms,
  `-Dlc.bingDelayMs=NNN` p/ ajustar). OFF e downloads seguem paralelos; só a
  busca Bing é throttled. Regra: paralelismo alto quebra o Bing scraping.
- **Bing é INSTÁVEL/inseguro sob volume**: sob rate-limit/bloqueio ou p/ marca
  regional com índice fraco, devolve LIXO (logos jamf, brinquedos, ATÉ conteúdo
  adulto). Mitigado: SafeSearch estrito (`&adlt=strict` + cookie ADLT=STRICT) +
  denylist de domínios adultos em `BingImagesFonte`. Relevância no "tail" é
  limitada — fonte confiável de verdade = Google Custom Search (key) ou Cosmos.
  Sortear numa produto que já tem as 3 boas fotos cava no tail (pega piores).
- Busca individual (`BuscaProdutoService`) baixa candidatas EM PARALELO (pool 6)
  preservando ordem. `TelaBusca`: 3 slots com **botão "Sortear esta" por foto**
  (re-sorteia só o slot clicado, mantendo os outros) + "Sortear fotos" (as 3) +
  "Salvar estas". Fotos existentes entram nos slots como `Candidata` (md5) e podem
  ser re-sorteadas 1 a 1. Serve como revisão manual do que o batch não acertou.
- **Relevância Bing por nome** (`BingImagesFonte.ordenarPorRelevancia`): ranqueia
  as URLs por quantos tokens do nome limpo aparecem no caminho da URL — imagem
  com marca+produto (ex.: ".../leite-po-ccgl-integral-200g.jpg") sobe acima da
  genérica/outra marca. Resolve "vinha só leite/arroz genérico".
- **Fresh start**: batch NÃO checa mais arquivo no disco (removido jaTemImagem/
  PULADO). SELECT já filtra foto vazia → coluna limpa = sempre busca do topo,
  nunca tail. Tail só na busca individual quando o produto JÁ tem fotos salvas.
- **Fonte única por produto**: cascata percorre na ordem (OFF→Bing→Cosmos→Google)
  e a PRIMEIRA fonte que render vence — se OFF tem a foto, nem chega no Bing (não
  mistura fontes). Tabela do batch tem coluna **Fonte** mostrando de onde veio.
- Pegadinhas do download (Java 8 ImageIO): pedir `Accept: image/jpeg,image/png`
  no download (sem webp) senão vtex devolve webp que não decodifica; JPEG
  CMYK/progressivo é gravado com bytes crus se ≥20KB (`ImagemUtil.ehJpeg`).
- Toda foto é redimensionada para quadrado **250×250** (config `TAM_FOTO`),
  encaixe proporcional em canvas branco (`ImagemUtil.redimensionarQuadrado`).
- **PARALELO default = 1 (SEQUENCIAL)**: paralelizar o Bing faz ele bloquear e
  servir decoy (traqueostomia p/ achocolatado). Ruan preferiu sequencial (mais
  lento, mais assertivo). OFF/downloads ainda podem paralelizar se PARALELO>1.
- **DECISÃO FINAL (confiar no Bing)**: os filtros meus (e-commerce/marca/ranking)
  estavam DESCARTANDO imagens boas — Ruan provou no navegador que o Bing acha o
  CCGL fácil, dezenas de imagens certas na ordem. Removi `ordenarPorRelevancia`,
  `ehEcommerce`, `SINAIS_ECOMMERCE`, etc. Agora `BingImagesFonte` **confia na
  ORDEM do Bing** (igual ao site) e só aplica a **denylist adulta** (segurança).
  Lição: a SESSÃO real (cookies do bing.com) foi o que consertou o decoy; depois
  dela, filtrar é contraproducente.
- **Rotação de IP (proxy)** — decisão final do Ruan (DDG descartado: só proxeia o
  mesmo Bing; proxy sozinho já resolve; voltar ao LENTO atrasa a queima):
  `RotacaoProxy` (singleton) lê a lista do **rede.txt `PROXIES:`** (vírgula;
  `http:host:porta[:user:senha]`/`socks:host:porta`). Troca de IP: **proativo a
  cada 500** (fixo, `TROCAR_A_CADA`) **+ reativo** ao detectar bloqueio. Começa
  Só o Bing vai pelo proxy (downloads diretos).
  **Proxy público auto REMOVIDO** (Ruan testou: proxies grátis quase todos mortos/
  já bloqueados pelo Bing — churn inútil "299 restantes"). Voltou ao **IP direto**
  como antes (90%); bloqueio real sem lista → SEM IMAGEM.
  **Lista HARD-CODED** opcional em `RotacaoProxy.PROXIES_PADRAO` (constante; ou
  `PROXIES:` no rede.txt como override) — se preenchida, gira entre eles
  (proativo-500 + reativo, início aleatório, descarta morto). Vazio = direto.
  Não busca proxy da internet.
- **DetectorBloqueio (A+C)** + **FonteWebResiliente**: sinal B (imagem repetida)
  FOI REMOVIDO — dava falso-positivo em farmácia parecida e fazia o lote perder
  imagem boa (por isso a busca individual parecia mais acertiva que o INICIAR).
  Agora: A = domínio adulto; **C = conjunto inteiro é lixo** (nenhuma URL de loja
  E nenhuma casa com o nome) → bloqueio. Se NÃO bloqueado, confia na ordem do
  Bing (lote e individual iguais). Bloqueio → troca IP + tenta de novo; sem proxy
  → SEM IMAGEM. FonteWebResiliente recebe logger (mostra bloqueio/troca na tela).
- **Nome: prefixo/sufixo** (`NomeProdutoUtil`): remove prefixo de código no início
  ("N EMAMA..." → "EMAMA...", "- PROT..." → "PROT...") e o sufixo "%DN:0.00". O
  "N" causava busca da LETRA N (cartões de alfabeto) — bug real.
- **Segura-no-produto + pausa + refaz** (o núcleo p/ os 35k em background): quando
  o Bing bloqueia e não há proxy, `FonteWebResiliente` lança `BloqueioException`
  (≠ "sem imagem genuíno"). O laço (sequencial) NÃO marca o produto — **segura
  nele**; ao 2º sinal de bloqueio, `aguardarDesbloqueio()` entra em STANDBY com
  contador ("próxima verificação em MM:SS"), re-testa a cada `COOLDOWN_MIN`
  (padrão 15, `-Dlc.cooldownMin`) buscando um produto conhecido, e retoma sozinho
  quando o IP libera — **refazendo o MESMO produto** no IP limpo (não avança).
  Segurança: se logo após liberar o produto ainda "bloqueia" (falso-positivo do
  produto), marca SEM IMAGEM e segue (sem loop infinito). Reforço extra: como o
  SELECT só traz foto-vazia, reiniciar o app também retoma de onde parou.
  (EstadoBloqueio ficou só como contador do detector, sem controlar o fluxo.)
- **Relevância/nudez/rosto por CONTEÚDO da imagem = NÃO FEITO**: exige visão
  computacional/IA (offline/grátis não dá; heurística de URL não distingue aranha
  de remédio). Nudez já barrada por SafeSearch+denylist. A cura real das imagens
  erradas (aranha/pássaro/alfabeto) é o IP limpo — por isso a pausa+reset.
- **CHAVE: o Bing NÃO corta entrega — ele TROLLA** (devolve 24 imagens erradas).
  Logo "veio imagem" ≠ certo. Detecção = RELEVÂNCIA por N palavras.
- **Brecha da 1ª palavra (2026)**: o Bing "cai na 1ª palavra" — "ACETATO DE
  CIPROTERONA..." → folhas de acetato de papelaria (o Google acerta, o Bing não;
  é limitação da fonte, IP são/canário Coca OK). Antes o detector aceitava
  (URL tinha "acetato" = 1 token + era e-commerce). Fix: `DetectorBloqueio.
  filtrarRelevantes` agora exige a URL casar **≥2 palavras** do nome (min(2,n)),
  ignorando ruído (com/.com/rev/cdn/jpg...). Folha (só "acetato")→descartada;
  remédio (acetato+ciproterona+etinilestradiol)→mantido. `FonteWebResiliente`
  retorna só as que casam; nenhuma casou → BloqueioException → canário decide
  (são=SEM IMAGEM / queimado=pausa). Custo: imagem certa de URL opaca (ids/123.jpg,
  0 tokens) também cai em SEM IMAGEM — precisão > cobertura (escolha do Ruan).
  Removido o antigo sinal e-commerce-only e o `bloqueado()`/EstadoBloqueio do fluxo.
- **Brecha do genérico/1-palavra (2026-08)**: nome com 1 palavra útil casa qualquer
  imagem com ela — ex.: "TREMENDÃO" (apelido do Erasmo Carlos) trouxe foto do
  cantor; serviços ("PRODUTO TESTE", "INATIVO", "VISITA TECNICA") traziam lixo.
  Duas travas: (1) `NomeProdutoUtil.ehNaoProduto(nome)` → serviço/placeholder
  (TAXA/MENSALIDADE/VISITA/FORMATACAO/INATIVO/PRODUTO TESTE...) vai direto a SEM
  IMAGEM sem buscar (checado no `ImagemProdutoService.processarUmProduto`; regressão:
  preserva "FITA TESTE GLICEMIA", "...TRADICIONAL 160G"). (2) denylist NAO_PRODUTO
  no `DetectorBloqueio` (wiki/música/vídeo/redes/notícia: letras.mus, genius.com,
  spotify, scdn.co, globo/glbimg, youtube...) descarta a URL mesmo casando token.
  PEGADINHA: usar contains de "x.com" barrava "vtex.com" (drogaria!) — lista curada.
- **Log de execução**: `RegistroExecucao` grava `imagens/execucao.log` (UTF-8, append,
  timestamp via DataHora) — linha por produto (id|status|fotos|fonte|nome) + eventos
  de queima/pausa/canário/retomada; pula o tique de contagem (`contains("pausado.")`).
  Serve pra medir "até onde queima e quando retorna". `-Dlc.cooldownMin=N` afina o
  re-teste. Run real 2026-08-05: ~600 produtos, 0 queima (IP Proton, modo direto).
- **Dado já gravado errado NÃO se refaz sozinho** (SELECT pendentes = foto vazia).
  Pra reprocessar, zerar o `foto` dos afetados (UPDATE) — só em base de teste.
- **Filtro anti-pessoa (OpenCV)** — `DetectorPessoa` (util, singleton fail-safe):
  rosto frontal+perfil (Haar cascades) + corpo (HOG). Roda em `contemPessoa(byte[])`
  na imagem ORIGINAL antes do resize; detectou → descarta (nunca grava). Plugado no
  batch (`ImagemProdutoService.coletarImagens`) e na individual (`BuscaProdutoService.
  baixarEmParalelo`). Init em `TelaInicial` worker (idempotente); loga "Detector de
  pessoa: ATIVO/INATIVO". Dep OpenCV 4.9: `lib/opencv-490.jar` (já no classpath do
  project.properties), DLL `opencv_java490.dll` em {user.dir}/lib (auto-detecta
  opencv_java*.dll) e XMLs em {user.dir}/modelos. -D: lc.detectarCorpo, lc.modelosDir,
  lc.opencvDll. VERSÃO: OpenCV **4.5.5** (não 4.9!) — o 4.7+ é bytecode Java 11 e o
  projeto/JRE é Java 8 (UnsupportedClassVersionError). 4.5.5 = último com jar Java 8.
  BITNESS: o `java` do PATH é 32-bit (Program Files (x86), Client VM) → usar DLL **x86**
  (opencv_java455.dll de build/java/x86). Arquivos no projeto: lib/opencv-455.jar,
  lib/opencv_java455.dll (+ dist/lib), modelos/*.xml (+ dist/modelos). classpath em
  project.properties aponta opencv-455.jar. Fontes locais: C:\OPENcv\opencv455\opencv\build
  (4.5.5) e C:\OPENcv\opencv\build (4.9, NÃO usar). VERIFICADO ponta-a-ponta: compila
  contra o jar real Java 8 e roda ATIVO com o java 32-bit (DLL x86 carrega, Haar+HOG ok).
- **Robustez de imagem ruim (2026-08)**: JPEG CMYK/raster inválido fazia o ImageIO lançar
  RuntimeException ("Numbers of source Raster bands...") e DERRUBAVA o lote (parou em 49%).
  Fix: `ImagemUtil.decodificar` e `DownloadService.prepararImagem` capturam Exception (não só
  IOException); + try/catch por-URL e por-produto no `ImagemProdutoService` (imagem ruim pula;
  produto com erro vira ERRO e o lote SEGUE). Nada mais aborta a execução inteira.
- **DIREÇÃO DE PRODUTO (decidido 2026-08, ainda NÃO implementar — Ruan só tirou dúvidas
  p/ voltar no futuro)**: vender como **ferramenta SELF-HOSTED por cliente** (cada cliente
  roda na própria infra/IP → não queima IP central, reduz risco jurídico; vende licença, não
  imagens). Formato: **manter o app/tela atual** (não virar API/SaaS). Para virar vendável
  falta o ENTORNO (não o motor, que está pronto): (1) instalador 1-clique com tudo embutido
  (JRE + OpenCV DLL+cascades — hoje setup é manual e penoso); (2) licenciamento/trava por
  máquina; (3) config do banco do cliente (já tem rede.txt); (4) canal de update (Bing muda
  HTML); (5) EULA (cliente responsável pelo uso/imagens). Riscos que derrubaram SaaS central:
  ToS do Bing + copyright das imagens + queima de IP sob carga multi-cliente. Valor vendável =
  a CAMADA DE QUALIDADE (limpeza de nome, relevância ≥2 tokens, anti-domínio, anti-adulto,
  anti-pessoa OpenCV, OFF), não o scraping em si. Fluxo:
  FonteWebResiliente retorna se relevante, senão lança `BloqueioException`. O
  serviço então roda um **CANÁRIO** (`ipSaudavel()` busca "COCA COLA 2 LITROS"):
  canário certo = IP são → foi só aquele produto sem imagem (SEM IMAGEM, avança);
  canário errado = **IP QUEIMADO** → `aguardarDesbloqueio()` (pausa + contador,
  re-testa canário a cada COOLDOWN_MIN=15, `-Dlc.cooldownMin`) e **refaz o mesmo
  produto** (não avança i → nunca perde produto por queima). Canário cacheado 60s.
- **DESCOBERTA (brute force 2026)**: com os cabeçalhos de Chrome + sessão real, um
  IP LIMPO fez **150+ (e 265 na máquina do Ruan) buscas seguidas com 0 bloqueio**
  (`TesteForcaBruta`). Limite altíssimo. MAS o brute force só logava "veio imagem",
  não relevância — por isso o canário é essencial pra saber a queima de verdade.
  O limite é ALTO — os bloqueios rápidos de antes eram do IP já queimado por
  requests SEM header. Conclusão: com o app atual, IP limpo aguenta muito; o
  bloqueio RESETA com o tempo. Estratégia p/ 35k: rodar, e se queimar, pausar/
  trocar servidor VPN (Proton) = IP fresco. `TesteForcaBruta` (test/) mede o
  limite do IP atual (rodar na máquina do cliente).
- **Anti bot-detection (headers)**: HttpUtil/BingImagesFonte enviam Client Hints
  (`sec-ch-ua*`) + `Sec-Fetch-*` + `Upgrade-Insecure-Requests` de Chrome real —
  atrasa a queima do IP. NÃO elimina o bloqueio (é por IP); só estende a vida.
- **VERDADE DO BLOQUEIO (produto real)**: só resolve de verdade com IP limpo
  rotativo. Trocar wifi = IP limpo. Equivalente automático = **proxy residencial
  rotativo** (pago) no `PROXIES` (1 endpoint que gira IP por requisição) OU API
  oficial (Google Custom Search). Scraping grátis a 35k SEMPRE queima. VPN de 1 IP
  só NÃO é rotacionável pelo app (rotacionarAgora exige >=2 proxies).
- Confirmado por Ruan: IP limpo + confiar na ordem do Bing traz imagem CERTA
  (Confiança, Amendupa, Minuano, CCGL corretos). Futuro: rodar em background/bandeja,
  devagar, pra não queimar.
- **IP de teste do Claude está QUEIMADO** (dezenas de requisições) → localmente o
  Bing me devolve decoy/pornô; NÃO reflete o cliente. Validar SEMPRE no IP do
  cliente (limpo). Denylist adulta reforçada (eporner, thenude, porn, xxx...) como
  rede de segurança pro pior caso.
- **Performance**: batch processa `PARALELO` produtos em paralelo
  (rede no pool, gravação no banco serializada); delay só ENTRE retries; retry só
  em erro transitório — **4xx (403/404) falha na hora** (`HttpStatusException`).
  OFF 404 tratado como "sem imagem" (`HttpUtil.getTextoOuNull404`), sem log de erro.
- **Tela de busca individual** (`TelaBusca`, botão "Buscar produto"): busca por
  id/código de barras/nome; **sorteador** de fotos via `BuscaProdutoService`
  (a cada clique traz imagens diferentes por hash; semeado com hashes das fotos
  já salvas). Mostra miniaturas e só grava no "Salvar estas" (revisão leve).
- **Zero dependências novas** — só o `mysql-connector` (HTTP via HttpURLConnection,
  parsing por regex; sem Jsoup nem lib de JSON). Fontes atrás da interface
  `FonteImagem`.
- Classificação alimento: NCM (capítulo 02–23) → palavra-chave no nome → default.
- Testes em Java puro (`test/lc_imagens/TesteLogica.java`, Run File) porque o
  classpath de teste padrão LC não tem JUnit configurado.

Status: código completo, compila no JDK 1.8, testes passam; Open Food Facts e
download validados ao vivo. Falta o cliente testar contra banco real e a parte
de Google Images (scraping é frágil — risco conhecido).
