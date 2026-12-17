/**
 * Catálogo compartilhado do Migrador (sistemas de origem, grupos de tabelas e
 * campos do importador de Excel).
 *
 * Criado para a NOVA interface em etapas (`/assistente`). É uma cópia fiel dos
 * dados que hoje vivem dentro de `app/page.tsx` e `app/excel/page.tsx` — as
 * telas atuais NÃO foram alteradas (migração aditiva). Ao promover o assistente
 * para rota padrão, as telas antigas passam a importar daqui e as cópias locais
 * são removidas.
 *
 * IMPORTANTE: `value` de sistema e as chaves de tabela são o CONTRATO com o
 * worker Java — nunca renomear.
 */

import {
  SISTEMAS_CATALOGADOS,
  type SistemaCatalogado,
  type StatusSistema,
} from "./sistemasCatalogados";

export type { SistemaCatalogado, StatusSistema };

export type Sistema = {
  value: string;
  grupo: string;
  label: string;
  arquivo: string;
  sigla: string;
  logo?: string;
};

export const SISTEMAS: Sistema[] = [
  // ── Firebird ──
  { value: "syspdv",   grupo: "firebird",  label: "Syspdv",                 arquivo: ".FDB",           sigla: "SY" },
  { value: "gdoor",    grupo: "firebird",  label: "GDoor",                  arquivo: ".FDB",           sigla: "GD" },
  // UMA entrada, DOIS motores. O arquivo se chama CLIPP.FDB no legado e no Pro, e as 9
  // tabelas que o legado lê são subconjunto das 15 do Pro — o operador não tem como saber
  // qual é. Quem escolhe o motor é o banco, pelo DetectorClipp no worker. A entrada "clipp"
  // foi retirada daqui em 13/11/2026: em 23 jobs reais, as 13 concluídas rodaram o Pro e
  // nenhuma base de cliente era o legado.
  { value: "clippro",  grupo: "firebird",  label: "Clipp Store / Clip Pro", arquivo: ".FBK / .FDB",    sigla: "CS" },
  { value: "prodo",    grupo: "firebird",  label: "Prodo",                  arquivo: ".FDB",           sigla: "PD" },
  // Mesmo schema do Prodo (95/95 colunas medidas em 02/12/2026), motor próprio no worker.
  { value: "agilizesistemas", grupo: "firebird", label: "Agilize Sistemas", arquivo: ".FDB / .FBK",    sigla: "AG" },
  { value: "salepro",  grupo: "firebird",  label: "SalePro",                arquivo: ".FDB",           sigla: "SP" },
  { value: "farmax",   grupo: "firebird",  label: "Farmax",                 arquivo: ".FDB / .FBK",    sigla: "FA" },
  { value: "sgf",      grupo: "firebird",  label: "SGF - Gerenc. Farmacia", arquivo: ".FDB / .FBK",    sigla: "SF" },
  { value: "ecocentauro", grupo: "firebird", label: "ECO Centauro",       arquivo: ".ECO / .FDB",    sigla: "EK" },
  { value: "sgbr",     grupo: "firebird",  label: "SGBR",                   arquivo: ".FDB",           sigla: "SG" },
  { value: "smallsoft", grupo: "firebird", label: "Smallsoft",              arquivo: ".FDB / .FBK",    sigla: "SM" },
  { value: "sgasistemas", grupo: "firebird", label: "SGA Sistemas",        arquivo: ".FDB / .FBK",    sigla: "SS" },
  { value: "conectpdv",grupo: "firebird",  label: "Conect PDV",             arquivo: ".FDB",           sigla: "CN" },
  { value: "gfil",     grupo: "firebird",  label: "GFIL",                   arquivo: ".FDB liberado",  sigla: "GF" },
  { value: "sief",     grupo: "firebird",  label: "SIEF",                   arquivo: ".FDB / .FBK",    sigla: "SI" },
  { value: "megasys",  grupo: "firebird",  label: "MEGASYS (Santana Soft.)", arquivo: ".FDB / .FBK",   sigla: "MG" },
  { value: "satfacil", grupo: "firebird",  label: "SAT Facil",              arquivo: ".FDB / .FBK",    sigla: "SB" },
  // Promovido de SISTEMAS_CATALOGADOS ("Incompleto", 4 migracoes a mao) em 24/11/2026. Nao e'
  // preciso tirar do arquivo gerado: a linha 254 deste arquivo ja' filtra o catalogado que virou
  // implementado, e a tarja sobe para "Ok" sozinha.
  { value: "erpretaguarda", grupo: "firebird", label: "ERP Retaguarda",      arquivo: ".FDB / .FBK",   sigla: "ER" },
  // ── Whitelabel (padrão DESTAK/INFORTEC cXXXXXX) ──
  // Marcas diferentes do MESMO sistema: a numeração das tabelas é idêntica nas 26,
  // conferida script a script. No worker todas caem no mesmo motor
  // (MigracaoWhitelabel), que sonda a base para descobrir o que ela tem — não há
  // código por marca. O Athenas era um pacote próprio e foi absorvido em 16/09/2026.
  { value: "agnus",                 grupo: "firebird", label: "Agnus",                     arquivo: ".FDB / .FBK",         sigla: "AG" },
  { value: "arcasistemas",          grupo: "firebird", label: "ARCA Sistemas",             arquivo: ".FDB / .FBK",         sigla: "AS" },
  { value: "athenas",               grupo: "firebird", label: "Athenas",                   arquivo: ".FDB / .FBK",         sigla: "AT" },
  { value: "brnotas",               grupo: "firebird", label: "BR Notas",                  arquivo: ".FDB / .FBK",         sigla: "BN" },
  { value: "delphossistemas",       grupo: "firebird", label: "Delphos Sistemas",          arquivo: ".FDB / .FBK",         sigla: "DE" },
  { value: "destaksistemas",        grupo: "firebird", label: "Destak Sistemas",           arquivo: ".FDB / .FBK",         sigla: "DS" },
  { value: "elitecomercius",        grupo: "firebird", label: "Elite Comercius",           arquivo: ".FDB / .FBK",         sigla: "EC" },
  { value: "elitegerencial",        grupo: "firebird", label: "Elite Gerencial",           arquivo: ".FDB / .FBK",         sigla: "EG" },
  { value: "elitepdv",              grupo: "firebird", label: "Elite PDV",                 arquivo: ".FDB / .FBK",         sigla: "EP" },
  { value: "genesissistemas",       grupo: "firebird", label: "Genesis Sistemas",          arquivo: ".FDB / .FBK",         sigla: "GS" },
  { value: "infortec",              grupo: "firebird", label: "Infortec",                  arquivo: ".FDB / .FBK",         sigla: "IF" },
  { value: "invictos",              grupo: "firebird", label: "Invictos",                  arquivo: ".FDB / .FBK",         sigla: "IV" },
  { value: "keep",                  grupo: "firebird", label: "KEEP",                      arquivo: ".FDB / .FBK",         sigla: "KP" },
  { value: "maissimpplessistemas",  grupo: "firebird", label: "MAIS Simpples Sistemas",    arquivo: ".FDB / .FBK",         sigla: "MP" },
  { value: "mastersys",             grupo: "firebird", label: "Mastersys",                 arquivo: ".FDB / .FBK",         sigla: "MY" },
  { value: "maxpro",                grupo: "firebird", label: "Maxpro",                    arquivo: ".FDB / .FBK",         sigla: "MX" },
  { value: "mercurio",              grupo: "firebird", label: "Mercurio",                  arquivo: ".FDB / .FBK",         sigla: "MC" },
  { value: "perseu",                grupo: "firebird", label: "Perseu",                    arquivo: ".FDB / .FBK",         sigla: "PE" },
  { value: "sigem",                 grupo: "firebird", label: "Sigem",                     arquivo: ".FDB / .FBK",         sigla: "SM" },
  { value: "sigempdv",              grupo: "firebird", label: "Sigem PDV",                 arquivo: ".FDB / .FBK",         sigla: "SD" },
  { value: "siscomerciofirebird", grupo: "firebird", label: "Siscomercio - Firebird", arquivo: ".FDB / .FBK", sigla: "SF" },
  { value: "smartsys",              grupo: "firebird", label: "Smartsys",                  arquivo: ".FDB / .FBK",         sigla: "SS" },
  { value: "tacsoft",               grupo: "firebird", label: "Tacsoft",                   arquivo: ".FDB / .FBK",         sigla: "TC" },
  { value: "trindade",              grupo: "firebird", label: "Trindade",                  arquivo: ".FDB / .FBK",         sigla: "TD" },
  { value: "xfarmasysnet",          grupo: "firebird", label: "Xfarma - Sysnet",           arquivo: ".FDB / .FBK",         sigla: "XS" },
  { value: "bemasoft",              grupo: "postgres", label: "Bemasoft",                  arquivo: ".backup",             sigla: "BS" },
  { value: "r3software",            grupo: "postgres", label: "R3 Software / R3 Nucleo",   arquivo: ".backup",             sigla: "R3" },
  { value: "hotline",  grupo: "firebird",  label: "Host — Hotline",         arquivo: ".FDB",           sigla: "HL" },
  { value: "galago",   grupo: "firebird",  label: "Galago",                 arquivo: ".FDB / .FBK",    sigla: "GA" },
  { value: "acmil",    grupo: "firebird",  label: "ACMIL",                  arquivo: ".FDB / .FBK",    sigla: "AC" },
  { value: "neopdv",   grupo: "firebird",  label: "NEOPDV",                 arquivo: ".FDB / .FBK",    sigla: "NE" },
  // ODS 10 (Firebird 1.x/InterBase) — o mais antigo que o worker abre; ver EngineEmbedded.
  { value: "totalcontrol", grupo: "firebird", label: "Total Control / Control PDV", arquivo: ".FDB / .FBK", sigla: "TC" },
  // ── DBF (FoxPro/dBase): a pasta inteira e' o banco ──
  { value: "siac",     grupo: "dbf",       label: "SIAC",                   arquivo: "pasta .DBF (.zip)", sigla: "SI" },
  { value: "siscomsql", grupo: "sqlserver", label: "SISCOM (SQL Server 2000)", arquivo: ".MDF (SQL 2000)", sigla: "SQ" },
  // ── Paradox (Borland/BDE): a pasta inteira e' o banco ──
  { value: "sic",      grupo: "outros",    label: "SIC (WinSIC)",           arquivo: "pasta .DB (.zip)", sigla: "SC" },
  { value: "torge",    grupo: "sqlite",    label: "Torge",                  arquivo: ".db + relatorios (.zip)", sigla: "TO" },
  { value: "resulth",  grupo: "firebird",  label: "Result Business",        arquivo: ".FB / .FDB",     sigla: "RB" },
  { value: "interage", grupo: "firebird",  label: "Interage",               arquivo: ".FDB / .FBK",    sigla: "IT" },
  { value: "cplus",    grupo: "firebird",  label: "C-Plus",                 arquivo: ".FDB / .FBK",    sigla: "CP" },
  // Migra produto + estoque. Cliente, fornecedor e financeiro ficam bloqueados —
  // ver SISTEMA_GRUPOS_INDISPONIVEIS abaixo e o motivo lá.
  { value: "mercadinho", grupo: "firebird", label: "Mercadinho",            arquivo: ".FDB / .FBK",    sigla: "ME" },
  // Farmacia. O banco tem um ROLE SYSDBA que tranca o login de mesmo nome; quem entra e'
  // o FirebirdDonoBanco, pelo dono do banco (ver MigracaoTekSistemas).
  { value: "teksistemas", grupo: "firebird", label: "TEK Sistemas / Tekcommerce", arquivo: ".FDB / .FBK", sigla: "TK" },
  { value: "exata",    grupo: "firebird",  label: "Exata",                  arquivo: ".FDB / .FBK",    sigla: "EX" },
  { value: "raiol",    grupo: "firebird",  label: "Raiol Sistemas",         arquivo: ".FDB / .FBK",    sigla: "RS" },
  // ODS 13.1 (engine 5.0). Validado em banco real em 23/10/2026: 5.973 produtos, 184
  // clientes, 203 fornecedores, 1.053 titulos a receber (ver docs/estado/facilsistemas.md).
  { value: "facilsistemas", grupo: "firebird", label: "Facil Sistemas",     arquivo: ".FDB / .FBK",    sigla: "FS" },
  // FACILE (CHS Sistemas) — ODS 12 (engine 3.0). Outro fornecedor, nao confundir com o
  // "facilsistemas" acima. Medido em 07/12/2026: 5.777 produtos, 37 fornecedores (de 345
  // linhas duplicadas), 69 NCM, 7 CEST (ver docs/estado/facile.md).
  { value: "facile",   grupo: "firebird",  label: "Facile (CHS Sistemas)",  arquivo: ".FDB / .CHS",    sigla: "FC" },
  // ── PostgreSQL ──
  { value: "arpa",     grupo: "postgres",  label: "ARPA",                   arquivo: ".backup",        sigla: "AR" },
  // Promovido de SISTEMAS_CATALOGADOS ("Incompleto", 17 migracoes a mao) em 26/11/2026 — era o
  // sistema com mais entregas manuais do catalogo.
  { value: "uniplus",  grupo: "postgres",  label: "Uniplus",                arquivo: ".backup",        sigla: "UP" },
  // Mapeado do zero em 27/11/2026 (nao havia script do setor). Receber provado contra o
  // relatorio do proprio sistema; pagar sem baixa na origem — ver docs/estado/sysala.md.
  { value: "sysala",   grupo: "postgres",  label: "Sys-Ala",                arquivo: ".backup",        sigla: "SA" },
  // Mapeado do zero em 30/11/2026 (nao havia script do setor). MULTI-EMPRESA: o cliente manda
  // um .rar com uma pasta por loja, cada uma com seu DADOS.FDB, e cada banco vira uma empresa
  // do LC com seu proprio local de estoque. Um banco so' tambem funciona — ver
  // docs/estado/imendes.md.
  { value: "imendes",  grupo: "firebird",  label: "iMendes",                arquivo: ".FDB / .RAR",    sigla: "IM" },
  { value: "gestores", grupo: "postgres",  label: "Gestores / Brajan",      arquivo: ".backup",        sigla: "GB" },
  { value: "trido",    grupo: "postgres",  label: "Trido",                  arquivo: ".backup",        sigla: "TR" },
  { value: "lcweb",    grupo: "postgres",  label: "LC Web",                 arquivo: ".backup (PG 17)",sigla: "LW" },
  { value: "yzidro",   grupo: "postgres",  label: "Yzidro",                 arquivo: ".backup",        sigla: "YZ" },
  { value: "linkpro",  grupo: "postgres",  label: "Link Pro",               arquivo: ".backup",        sigla: "LP" },
  { value: "sigecomplus", grupo: "postgres", label: "Sigecom Plus",          arquivo: ".backup",        sigla: "SG" },
  { value: "gestaoloja", grupo: "postgres", label: "Gestão Loja / GC Sistemas", arquivo: ".backup",      sigla: "GC" },
  { value: "alterdata", grupo: "postgres", label: "Alterdata Shop",          arquivo: ".backup",        sigla: "AL" },
  { value: "atualsistemas", grupo: "postgres", label: "Atual Sistemas / Integra", arquivo: ".tar / .backup", sigla: "AS" },
  // LE STORE: o banco de origem se chama SOFTMOBILE (nome interno da Automatec), então o
  // operador não acha o nome do sistema olhando o backup — é pelo .backup mesmo.
  { value: "lestore",  grupo: "postgres",  label: "LE Store / Automatec",     arquivo: ".backup (PG 17)", sigla: "LE" },
  // SUPERNET: o backup traz DUAS empresas no mesmo banco (prefixos supernet_ e deposito_);
  // só o supernet_ tem cadastro. Não tem contas a pagar.
  { value: "supernet", grupo: "postgres",  label: "Supernet",                 arquivo: ".backup (PG 9.1)", sigla: "SU" },
  // ── SQL Server ──
  { value: "vrsystem", grupo: "sqlserver", label: "E-Trade / VR System",    arquivo: ".MDF+.LDF ou .BAK", sigla: "VR" },
  { value: "sicnet",   grupo: "sqlserver", label: "Sicnet",                 arquivo: ".BAK",           sigla: "SC" },
  { value: "better",   grupo: "sqlserver", label: "Better Desktop",         arquivo: ".BAK",           sigla: "BT" },
  // RCA FARMA: o nome e do fabricante do software, nao do ramo — a base medida em 14/12/2026
  // e de um supermercado. Uma empresa so, um preco por produto; fornecedor e contas a pagar
  // nao existem na origem (PessoaFornecedor e ContasAPagar com 0 linhas).
  // ATENCAO: existe um "RCA (.DBF)" catalogado em sistemasCatalogados.ts que e OUTRO
  // sistema (confirmado com o operador em 14/12/2026). Em 14/12 um job real foi enviado
  // no "rca" por engano: o worker nao tem step para ele, caiu no caminho padrao Firebird
  // e devolveu "is not a valid database" para um .bak de SQL Server. O rotulo do outro
  // leva o ".DBF" justamente para nao se confundir com este.
  { value: "rcafarma", grupo: "sqlserver", label: "RCA Farma",              arquivo: ".BAK",           sigla: "RF" },
  { value: "hiper",    grupo: "sqlserver", label: "Hiper",                  arquivo: ".BAK",           sigla: "HP" },
  { value: "esystem",  grupo: "sqlserver", label: "ESystem / Amazon System",arquivo: ".MDF+.LDF",      sigla: "ES" },
  { value: "rm",       grupo: "sqlserver", label: "RM Sistemas",            arquivo: ".MDF+.LDF",      sigla: "RM" },
  { value: "moderniza",grupo: "sqlserver", label: "Moderniza / Lojamix",    arquivo: ".BAK",           sigla: "MZ" },
  /* SUPORTEWERE: o pacote traz DEZENAS de .BAK (um por módulo do ERP) e a migração usa
     três — cadastro, estoque e financeiro. Mande o .rar inteiro, sem separar os arquivos:
     o worker acha os companheiros dentro da mesma pasta. */
  { value: "suportewere", grupo: "sqlserver", label: "Suporte Were (sg01)", arquivo: ".BAK (vários)",  sigla: "SW" },
  { value: "nortesys", grupo: "sqlserver", label: "Nortesys",               arquivo: ".MDF+.LDF / .BAK", sigla: "NO" },
  { value: "cmmsistemas", grupo: "sqlserver", label: "CMM Sistemas",       arquivo: ".BAK / .MDF",    sigla: "CS" },
  { value: "jcsistemas", grupo: "sqlserver", label: "JC Sistemas",         arquivo: ".BAK / .MDF",    sigla: "JS" },
  { value: "ssrestro", grupo: "sqlserver", label: "SS Restro",             arquivo: ".BAK / .MDF",    sigla: "SR" },
  { value: "atxxpert", grupo: "sqlserver", label: "ATX Xpert",             arquivo: ".MDF+.LDF / .BAK", sigla: "AX" },
  // CONTROLA ESTOQUE: .bak SQL Server (banco "BancoEstoque" na origem). Origem sem nenhuma
  // FK e com todo valor em varchar pt-BR; sem CST e sem CEST, tributação 100% pelo regime.
  // O a pagar é a própria nota de entrada e liga ao fornecedor por CNPJ — o idFornecedor
  // da entrada aponta para a empresa errada. Ver ControlaEstoquePagarStep.
  { value: "controlaestoque", grupo: "sqlserver", label: "Controla Estoque", arquivo: ".BAK / .MDF",    sigla: "CE" },
  // ── MySQL ──
  { value: "digisat",  grupo: "mysql",     label: "Digisat",                arquivo: ".zip · .xlsx",   sigla: "DG" },
  { value: "sti3",     grupo: "mysql",     label: "STI3 Power Stock",       arquivo: ".sql",           sigla: "S3" },
  { value: "ecffs",    grupo: "mysql",     label: "ECF FS",                 arquivo: ".sql",           sigla: "EF" },
  { value: "tcl",      grupo: "mysql",     label: "TCL ERP",                arquivo: ".sql",           sigla: "TC" },
  { value: "i9amazon", grupo: "mysql",     label: "I9 Amazon / I9 Empresa", arquivo: ".sql",           sigla: "IA" },
  { value: "torontoweb", grupo: "mysql",   label: "Toronto Web", arquivo: ".sql",                  sigla: "TW" },
  { value: "supermarket", grupo: "mysql",  label: "Supermarket / Sam System", arquivo: ".sql",         sigla: "SM" },
  { value: "sysloja",  grupo: "mysql",     label: "SYS LOJA / Tk2000",      arquivo: ".sql",           sigla: "SL" },
  { value: "pontti",   grupo: "mysql",     label: "Pontti Sistemas",        arquivo: ".sql",           sigla: "PT" },
  { value: "quicksys", grupo: "mysql",     label: "Quicksys",               arquivo: ".sql",           sigla: "QS" },
  { value: "sysonpdv", grupo: "mysql",     label: "SYSON PDV",              arquivo: ".sql",           sigla: "SY" },
  { value: "herasistemas", grupo: "mysql", label: "HERA Sistemas / Gestão Fácil", arquivo: ".sql",   sigla: "HR" },
  // PALLAS: PDV de restaurante/loja. O dump traz CREATE DATABASE/USE e o banco chama-se
  // sempre "sispallas". O a receber não é título: é saldo de conta corrente de correntista,
  // tirado de movimento.valor1 — ver PallasReceberStep.
  { value: "pallas",   grupo: "mysql",     label: "PALLAS",                 arquivo: ".sql",           sigla: "PL" },
  // VSM (farmácia): dump de mysqldump com CREATE DATABASE/USE — o banco chama-se "myouro",
  // não "ouro_farma". 1.056 tabelas, ~2,4 GB; o restore completo levou 209 s na medição.
  { value: "ourofarmavsm", grupo: "mysql", label: "OURO Farma VSM",              arquivo: ".sql",   sigla: "OF" },
  // HARDCLUB AUTOMAÇÃO (farmácia): mysqldump 5.5 sem CREATE DATABASE/USE; o worker restaura
  // no schema "cumbica". Cliente é o beneficiário de convênio (empresa vira convênio).
  { value: "hardclub", grupo: "mysql",     label: "HARDCLUB AUTOMAÇÃO",     arquivo: ".sql",           sigla: "HC" },
  // LC DASHBOARD: o painel na nuvem da própria LC. O cliente manda um .rar com UM DUMP POR
  // TABELA (db_<codigo>_produto.sql, _saldoproduto.sql, …) — por isso o arquivo aceito é o
  // compactado, e não um .sql solto: sozinho, o dump do produto vem sem o estoque.
  { value: "lcdashboard", grupo: "mysql",   label: "LC Dashboard",           arquivo: ".rar · .zip",    sigla: "LD" },
  // ── Access (o banco é um arquivo .mdb só, sem servidor) ──
  { value: "bstsystem", grupo: "access", label: "BST System",           arquivo: ".MDB (às vezes nomeado .sql)", sigla: "BS" },
  // SHOFICINA (oficina mecânica): .MDB do Access. O "em aberto" dos títulos é a coluna PAGO,
  // não a conta das colunas ECF_* — ver ShUtil.emAberto no worker.
  { value: "shoficina", grupo: "access", label: "Shoficina",             arquivo: ".MDB / .ACCDB", sigla: "SH" },
  // ── SQLite (o banco é um arquivo só, sem servidor) ──
  { value: "navivendas", grupo: "sqlite", label: "NAVI Vendas / PDV+",   arquivo: ".db",            sigla: "NV" },
  { value: "gestorpdv", grupo: "sqlite",  label: "Gestor PDV",             arquivo: ".db",            sigla: "GP" },
  { value: "planasistemasmorpheus", grupo: "firebird", label: "Plana Sistemas - Morpheus", arquivo: ".GDB / .FDB / .FBK", sigla: "PS" },
  { value: "datacaixatopmaster", grupo: "firebird", label: "Datacaixa TOP Master", arquivo: ".FDB / .FBK", sigla: "DT" },
  { value: "solucaomendes", grupo: "firebird", label: "Solução Mendes",       arquivo: ".GDB / .FDB / .FBK", sigla: "SM" },
  { value: "gigatron", grupo: "firebird", label: "Gigatron",                  arquivo: ".FDB / .FBK", sigla: "GI" },
  { value: "hos",      grupo: "firebird", label: "HOS",                       arquivo: ".FDB / .FBK", sigla: "HO" },
  // Vendido em duas versoes: .FDB num cliente, .MDF/.BAK noutro. Ver SISTEMAS_DOIS_BANCOS.
  { value: "lsinsgestor", grupo: "firebird", label: "LSI Nsgestor / NS Gestor", arquivo: ".FDB / .FBK · .BAK / .MDF", sigla: "LN" },
  // ── NexusDB (a origem e' uma pasta com um arquivo por tabela) ──
  { value: "nex",      grupo: "nexusdb",   label: "NEX",                    arquivo: ".zip · .rar (pasta Dados)", sigla: "NX" },
  // ── Planilha (origem não é banco) ──
  { value: "excel",    grupo: "excel",     label: "Excel / Planilha",       arquivo: ".xlsx · .xls · .csv", sigla: "XL" },
  { value: "velosistemas", grupo: "excel", label: "VELO Sistemas",          arquivo: ".xlsx · .xls · .csv", sigla: "VS" },
  { value: "meuerponline", grupo: "excel", label: "MEU ERP Online",         arquivo: ".xlsx · .xls · .csv", sigla: "ME" },
  { value: "smbstore", grupo: "excel",     label: "SMB Store",              arquivo: ".xlsx · .xls · .csv", sigla: "SS" },
  // SYSMARKET: o banco é SQL Server 2000 e o .MDF não abre em container nenhum. A origem
  // prática é o export de produtos do próprio sistema — um .txt de LARGURA FIXA, que a tela
  // de planilha reconhece sozinha pelo cabeçalho e pela largura da linha (lib/sysmarketTxt.ts).
  { value: "sysmarket", grupo: "excel",    label: "Sysmarket",              arquivo: ".txt (export do sistema)", sigla: "SK" },

  // BLING: ZIP exportado do site (produtos.xls + contatos/contas em .csv). NAO entra em
  // SISTEMAS_PLANILHA de proposito — o ZIP sobe pelo fluxo normal e quem le' e' o worker
  // (LeitorBling), nao a tela /excel de mapear coluna a mao: o layout do export e' fixo.
  { value: "bling", grupo: "excel",        label: "Bling",                  arquivo: ".zip (backup do site)", sigla: "BL" },
];

export const SISTEMAS_GRUPOS = [
  { key: "firebird",   titulo: "Firebird",   emoji: "🔥", cor: "#f0803c" },
  { key: "postgres",   titulo: "PostgreSQL", emoji: "🐘", cor: "#4a90d9" },
  { key: "sqlserver",  titulo: "SQL Server", emoji: "🟥", cor: "#e0574c" },
  { key: "mysql",      titulo: "MySQL",      emoji: "🐬", cor: "#12a5b8" },
  { key: "sqlite",     titulo: "SQLite",     emoji: "🪶", cor: "#7a63c7" },
  { key: "nexusdb",    titulo: "NexusDB (pasta de arquivos)", emoji: "🗂️", cor: "#c2893f" },
  { key: "excel",      titulo: "Planilha (sem banco de origem)", emoji: "📄", cor: "#1fa971" },
  // grupos que só existem no catálogo de sistemas ainda não mapeados
  { key: "access",     titulo: "Access",     emoji: "🗄️", cor: "#b05ec2" },
  { key: "dbf",        titulo: "DBF / Clipper", emoji: "🧱", cor: "#8a8f9c" },
  { key: "outros",     titulo: "Outros bancos (Paradox, SQLite, Oracle, Mongo)", emoji: "🧩", cor: "#6b7180" },
  { key: "indefinido", titulo: "Origem a confirmar", emoji: "❔", cor: "#9aa0ad" },
] as const;

export const GRUPO_INFO: Record<string, { titulo: string; emoji: string; cor: string }> =
  Object.fromEntries(SISTEMAS_GRUPOS.map((g) => [g.key, { titulo: g.titulo, emoji: g.emoji, cor: g.cor }]));

/* ─── Lista exibida no seletor ──────────────────────────────────────────────
   SISTEMAS = contrato com o worker (migração automática, tarja "Ok").
   SISTEMAS_CATALOGADOS = conhecidos pelo setor via script manual, ainda sem
   mapeamento em Java (tarja "Mapeado" ou "Incompleto"). O seletor mostra os
   dois juntos, na mesma organização por banco de origem, para o cliente achar
   o nome do sistema dele. Quando um catalogado é implementado, ele migra para
   SISTEMAS e a tarja sobe para "Ok" sozinha.                                */

export type SistemaUI = {
  value: string;
  grupo: string;
  label: string;
  arquivo: string;
  sigla: string;
  status: StatusSistema;
  cobertura?: string[];
  faltando?: string[];
  migracoes?: number;
  temScript?: boolean;
};

const VALORES_IMPLEMENTADOS = new Set(SISTEMAS.map((s) => s.value));
const CATALOGADO_POR_VALUE: Record<string, SistemaCatalogado | undefined> =
  Object.fromEntries(SISTEMAS_CATALOGADOS.map((s) => [s.value, s]));

/* Um sistema que entrou em SISTEMAS não pode aparecer de novo pela lista de catalogados.
   Não é só repetição no carrossel: o Object.fromEntries abaixo faz o ÚLTIMO vencer, e a
   entrada catalogada (status "incompleto") sobrescreveria a implementada — estaImplementado()
   passaria a dizer NÃO para um sistema que o worker migra. Nunca apareceu porque até
   16/09/2026 nenhum value existia nas duas listas; com as 26 marcas whitelabel promovidas de
   uma vez, passou a existir.

   O que o catálogo tem de história (quantas migrações já foram feitas, se há script) é
   preservado; cobertura/faltando não, porque num sistema implementado quem decide o que vem
   é a base sondada, não a anotação do catálogo. */
export const SISTEMAS_UI: SistemaUI[] = [
  ...SISTEMAS.map((s) => {
    const cat = CATALOGADO_POR_VALUE[s.value];
    return {
      ...s,
      status: "ok" as const,
      migracoes: cat?.migracoes,
      temScript: cat?.temScript,
    };
  }),
  ...SISTEMAS_CATALOGADOS.filter((s) => !VALORES_IMPLEMENTADOS.has(s.value)),
];

const SISTEMA_POR_VALUE: Record<string, SistemaUI> =
  Object.fromEntries(SISTEMAS_UI.map((s) => [s.value, s]));

/** Dados de exibição de um sistema (implementado ou catalogado). */
export const sistemaUI = (value: string): SistemaUI | undefined => SISTEMA_POR_VALUE[value];

/** true = o worker migra este sistema hoje (está no contrato). */
export const estaImplementado = (value: string): boolean =>
  SISTEMA_POR_VALUE[value]?.status === "ok";

/* ─── Carrossel do seletor de sistemas ─────────────────────────────────────
   Cada categoria mostra no máximo `SISTEMAS_POR_PAGINA` cartões por página; o
   resto vai para as páginas seguintes, seguindo a ordem alfabética.          */

/** Máximo de sistemas por página do carrossel (grade de 4 × 3 no desktop). */
export const SISTEMAS_POR_PAGINA = 12;

/** Sistemas de um grupo em ordem alfabética — também define a quebra de páginas. */
export function sistemasDoGrupo(grupo: string): SistemaUI[] {
  return SISTEMAS_UI.filter((s) => s.grupo === grupo)
    .sort((a, b) => a.label.localeCompare(b.label, "pt-BR"));
}

/** Busca por nome (sem acento/caixa) em todos os sistemas — implementados primeiro. */
export function buscarSistemas(termo: string, limite = 36): SistemaUI[] {
  const alvo = normalizarTexto(termo);
  if (alvo.length < 2) return [];
  const semEspaco = alvo.replace(/ /g, "");
  const ordem: Record<StatusSistema, number> = { ok: 0, mapeado: 1, incompleto: 2 };

  /**
   * Nome EXATO na frente, depois quem COMEÇA com o termo, e só então quem o contém no meio.
   *
   * Sem isso, o desempate caía em número de migrações e um nome curto perdia a busca pelo
   * próprio nome: "HOS" devolvia "Delphos Sistemas" (Delp·hos) em 1º. Não é detalhe de
   * ordenação — `acharSistemaSugerido` chama esta função com limite 1 e seleciona o topo
   * sozinho, então em 10/11/2026 a solicitação de um cliente HOS entrou como delphossistemas
   * e a migração morreu no ProdutoStep procurando a tabela C000025 do whitelabel.
   */
  const posto = (s: SistemaUI) => {
    const label = normalizarTexto(s.label);
    if (label === alvo || s.value === semEspaco) return 0;
    if (label.startsWith(alvo) || s.value.startsWith(semEspaco)) return 1;
    return 2;
  };

  return SISTEMAS_UI
    .filter((s) => normalizarTexto(s.label).includes(alvo) || s.value.includes(semEspaco))
    .sort((a, b) => posto(a) - posto(b)
      || ordem[a.status] - ordem[b.status]
      || (b.migracoes ?? 0) - (a.migracoes ?? 0)
      || a.label.localeCompare(b.label, "pt-BR"))
    .slice(0, limite);
}

/** Total de páginas de uma lista de sistemas (nunca menor que 1). */
export function paginasDoGrupo(total: number): number {
  return Math.max(1, Math.ceil(total / SISTEMAS_POR_PAGINA));
}

/**
 * Nomes resumidos de uma fatia de sistemas — usado para dizer, em texto, QUAIS
 * sistemas estão na outra página (para o usuário não achar que faltou algum).
 */
export function nomesResumidos(itens: Sistema[], limite = 3): string {
  const nomes = itens.slice(0, limite).map((s) => s.label);
  const resto = itens.length - nomes.length;
  return nomes.join(", ") + (resto > 0 ? ` e mais ${resto}` : "");
}

/* Origens por tipo de arquivo — espelham os Sets de app/page.tsx. */
export const SISTEMAS_POSTGRES  = new Set(["arpa", "gestores", "trido", "lcweb", "yzidro", "linkpro", "sigecomplus", "gestaoloja", "alterdata", "atualsistemas", "lestore", "supernet"]);

/**
 * Sistemas em que o operador escolhe QUAL coluna de preço da origem vira cada preço do LC.
 *
 * Existe porque há origem com mais faixas de preço do que o LC e com nomes que mentem. No
 * "SISCOM" em SQL Server 2000 são quatro faixas calculadas sobre o mesmo custo
 * (`C_FINAL × margem`), e `PRECO_MINIMO` não é o menor nem `PRECO2` é o preço 2 — medido em
 * 19/11/2026: VENDA < PRECO_MINIMO < PRECO2 < VENDAV em 7.568 de ~7.900 produtos. Cada loja
 * usa as faixas de um jeito, então chumbar o de-para acerta num cliente e erra no seguinte.
 */
export const PRECOS_DA_ORIGEM: Record<string, { valor: string; label: string }[]> = {
  siscomsql: [
    { valor: "VENDAV",       label: "VENDAV — a mais cara (margem 1)" },
    { valor: "PRECO2",       label: "PRECO2 — margem 2" },
    { valor: "PRECO_MINIMO", label: "PRECO_MINIMO — margem 3" },
    { valor: "VENDA",        label: "VENDA — a mais barata (margem 4)" },
  ],
};

/** Escolha inicial: a escada inteira, do mais caro para o mais barato. */
export const PRECOS_PADRAO: Record<string, string[]> = {
  siscomsql: ["VENDAV", "PRECO2", "PRECO_MINIMO", "VENDA"],
};

/** O sistema pergunta o de-para de preço? */
export const exigeEscolhaDePreco = (sistema: string) => sistema in PRECOS_DA_ORIGEM;

export const SISTEMAS_SQLSERVER = new Set(["siscomsql", "vrsystem", "sicnet", "better", "hiper", "esystem", "rm", "moderniza", "cmmsistemas", "nortesys", "jcsistemas", "ssrestro", "suportewere", "atxxpert", "controlaestoque"]);
export const SISTEMAS_MYSQL     = new Set(["digisat"]);

/**
 * Sistemas vendidos em DUAS versões de banco: o mesmo produto roda em Firebird num cliente e
 * em SQL Server noutro. Quem decide não é o nome do sistema, é o arquivo que o operador
 * envia — no worker isso sai por `RegistroSistemas.VARIANTES`. Aqui a tela precisa aceitar
 * as extensões das duas pontas, senão o operador não consegue nem subir o arquivo.
 */
export const SISTEMAS_DOIS_BANCOS = new Set(["lsinsgestor"]);

/**
 * Sistemas cujo job de BANCO aceita, além do backup, as planilhas de contas a receber e a pagar.
 *
 * <p>Existe porque backup nem sempre traz o financeiro. O do HIPER (COMERCIAL DIAS, 16/11/2026)
 * chegou com o cadastro inteiro — 83 entidades, os 44 nomes do relatório conferindo um a um — e
 * `documento_receber`/`documento_pagar` com ZERO linhas: os títulos moram na nuvem do fabricante
 * e o que o cliente consegue exportar é a planilha da tela. Sem isto a migração sairia com o
 * cadastro certo e nenhuma conta.
 *
 * <p>O mecanismo por dentro é genérico (leitura, auxiliar do upload, steps do Excel). Só a lista
 * é curta de propósito: cada sistema entra depois de alguém conferir que o relatório dele é
 * reconhecido.
 */
export const SISTEMAS_CONTAS_POR_PLANILHA = new Set(["hiper"]);

/** Este sistema aceita planilha de contas junto com o banco? */
export function aceitaContasPlanilha(sistema: string): boolean {
  return SISTEMAS_CONTAS_POR_PLANILHA.has(sistema);
}

/** As duas vagas de upload de contas, na ordem em que aparecem na tela. */
export const CONTAS_HIPER_SLOTS = [
  { tipo: "receber" as const, label: "Contas a receber (relatório do Hiper)", emoji: "💰" },
  { tipo: "pagar" as const, label: "Contas a pagar (relatório do Hiper)", emoji: "🧾" },
];
export const SISTEMAS_MYSQLDUMP = new Set(["sti3", "ecffs", "tcl", "supermarket", "sysloja", "pontti", "quicksys", "sysonpdv", "herasistemas", "i9amazon", "ourofarmavsm", "pallas", "hardclub", "torontoweb"]);
/** Origem é um arquivo SQLite: sem servidor, sem restore — o worker abre o arquivo. */
export const SISTEMAS_SQLITE = new Set(["navivendas", "gestorpdv"]);

/**
 * Origem é uma PASTA de arquivos, não um arquivo: o NexusDB guarda uma tabela por .nx1 e o
 * worker lê todos. O operador envia a pasta `Dados` compactada.
 */
export const SISTEMAS_NEXUSDB = new Set(["nex"]);
/**
 * Origem é uma PASTA de arquivos .DBF (FoxPro/dBase), um por tabela — só compactada dá para
 * enviar. O worker lê os arquivos direto, sem servidor nem driver.
 */
export const SISTEMAS_DBF = new Set(["siac"]);
/**
 * Origem é uma PASTA de arquivos .DB do Paradox (Borland/BDE), um por tabela, com o memo num
 * .MB ao lado — só compactada dá para enviar. O worker lê os arquivos direto: não existe
 * driver JDBC de Paradox com licença que sirva a produto fechado.
 */
export const SISTEMAS_PARADOX = new Set(["sic"]);
/**
 * Origem é um banco Access (.mdb / Jet 3) de arquivo único. O worker carrega as tabelas num
 * banco de trabalho e migra dali.
 *
 * O BST System entrega o backup com o nome terminando em **.sql**, apesar de o conteúdo ser
 * Access — por isso essa extensão também é aceita. Quem decide o formato é a assinatura do
 * cabeçalho do arquivo, no worker, não o nome.
 */
export const SISTEMAS_ACCESS = new Set(["bstsystem", "shoficina"]);
/**
 * TORGE: o ZIP leva o SQLite do PDV MAIS os relatórios do sistema online (contas a receber e
 * custo em .csv, fornecedores em .pdf) — nenhum deles existe dentro do banco.
 */
export const SISTEMAS_ZIP_COM_RELATORIOS = new Set(["torge"]);

/**
 * O que precisa estar DENTRO do pacote (.zip/.rar), por sistema.
 *
 * Para quase todo sistema o pacote leva um arquivo só e não há o que explicar. O TORGE é a
 * exceção: metade do cadastro está no banco do PDV e metade nos relatórios do sistema online,
 * e o worker lê os quatro. Faltando um, aquele grupo migra vazio — e hoje o operador só
 * descobre isso DEPOIS de rodar, olhando um número zerado.
 *
 * Fica aqui, ao lado do resto do que se sabe de cada sistema, e aparece na etapa "O que
 * migrar" para o operador conferir ANTES de ir buscar os arquivos com o cliente.
 */
export type ArquivoDoPacote = { arquivo: string; traz: string };

export const ARQUIVOS_DO_PACOTE: Record<string, ArquivoDoPacote[]> = {
  torge: [
    { arquivo: "TorgeDB.db",
      traz: "o banco do PDV — produtos e clientes" },
    { arquivo: "ContasReceber.csv",
      traz: "os títulos em aberto, que não existem dentro do banco" },
    { arquivo: "ListagemProdutos.csv",
      traz: "o preço de custo, que não existe dentro do banco" },
    { arquivo: "Relatorio_Listagem_de_Fornecedores.pdf",
      traz: "os fornecedores, que não existem nem como tabela no banco" },
  ],
};
/**
 * Origem é PLANILHA, não banco: o operador envia um arquivo por entidade (produtos,
 * clientes, contas a receber) e mapeia as colunas na tela. O VELO entra aqui porque o
 * sistema não entrega banco — o que ele exporta são esses relatórios.
 */
export const SISTEMAS_PLANILHA = new Set(["excel", "velosistemas", "meuerponline", "smbstore", "sysmarket"]);

/**
 * Sistemas que migram das DUAS formas — banco ou planilha —, e quem escolhe é o operador.
 *
 * O DIGISAT entrega o banco inteiro para quem tem o sistema, mas quem só quer o cadastro
 * recebe os relatórios que ele exporta ("Lista de produtos" e "Lista de produtos com
 * tributos"). É o mesmo Digisat para o operador, então é a mesma entrada da lista: o modo
 * aparece depois de escolher o sistema.
 */
export const SISTEMAS_PLANILHA_OPCIONAL = new Set(["digisat"]);

/** Extensões por grupo — usado só para os sistemas catalogados (sem contrato). */
const EXTENSOES_POR_GRUPO: Record<string, string> = {
  firebird:  ".fdb,.fbk,.gbk,.gdb,.zip,.rar",
  postgres:  ".backup,.dump,.sql,.zip,.rar",
  sqlserver: ".bak,.mdf,.ldf,.zip,.rar",
  mysql:     ".sql,.zip,.rar",
  excel:     ".xlsx,.xls,.csv,.zip,.rar",
  nexusdb:   ".zip,.rar",
  access:    ".mdb,.accdb,.zip,.rar",
  dbf:       ".dbf,.zip,.rar",
};

/** Extensões aceitas no input de arquivo, por sistema. */
export function accitaExtensoes(sistema: string): string {
  // Planilha: o mesmo conjunto para todos os sistemas que migram por relatório.
  if (SISTEMAS_PLANILHA.has(sistema)) return ".xlsx,.xls,.csv";
  // NAVI Vendas / PDV+: o banco e' um arquivo SQLite unico (navi_db.db).
  if (SISTEMAS_SQLITE.has(sistema)) return ".db,.sqlite,.sqlite3,.zip,.rar";
  // NEX: a origem e' a pasta "Dados" inteira — so' compactada da' para enviar.
  if (SISTEMAS_NEXUSDB.has(sistema)) return ".zip,.rar";
  // SIAC: a origem e' a pasta com os .DBF inteira — so' compactada da' para enviar.
  if (SISTEMAS_DBF.has(sistema)) return ".zip,.rar";
  if (SISTEMAS_PARADOX.has(sistema)) return ".zip,.rar";
  // BST System: o backup e' Access, mas sai do sistema do cliente com nome .sql.
  if (SISTEMAS_ACCESS.has(sistema)) return ".mdb,.accdb,.sql,.zip,.rar";
  // TORGE: o .db sozinho nao basta — tem de vir compactado com os relatorios ao lado.
  if (SISTEMAS_ZIP_COM_RELATORIOS.has(sistema)) return ".zip,.rar";
  // ECO CENTAURO entrega o banco com a extensao .ECO — e' um Firebird comum com outro nome.
  if (sistema === "ecocentauro") return ".eco,.fdb,.fbk,.zip,.rar";
  // Sistemas implementados: comportamento idêntico ao de sempre (contrato).
  // Firebird E SQL Server no mesmo sistema: a tela aceita as duas pontas.
  if (SISTEMAS_DOIS_BANCOS.has(sistema)) return ".fdb,.fbk,.gdb,.bak,.mdf,.ldf,.zip,.rar";
  if (SISTEMAS_SQLSERVER.has(sistema)) return ".bak,.mdf,.ldf,.zip,.rar";
  if (SISTEMAS_POSTGRES.has(sistema))  return ".backup,.dump,.sql,.zip,.rar";
  if (SISTEMAS_MYSQLDUMP.has(sistema)) return ".sql,.zip,.rar";
  if (SISTEMAS_MYSQL.has(sistema))     return ".zip,.rar";
  // Catalogado: o grupo do catálogo diz o tipo de arquivo esperado.
  const cat = SISTEMA_POR_VALUE[sistema];
  if (cat && cat.status !== "ok") return EXTENSOES_POR_GRUPO[cat.grupo] ?? "";
  return ".fdb,.fbk,.gbk,.gdb,.zip,.rar";
}

/** SQL Server aceita par .MDF + .LDF (upload de 2 arquivos). */
export const aceitaMultiplos = (sistema: string) =>
  SISTEMAS_SQLSERVER.has(sistema)
  || SISTEMAS_DOIS_BANCOS.has(sistema)
  || (SISTEMA_POR_VALUE[sistema]?.status !== "ok"
      && SISTEMA_POR_VALUE[sistema]?.grupo === "sqlserver");

/* Grupos de tabelas indisponíveis por sistema (origem não tem o dado, ou o worker
   ainda não tem step para ele). Sem a declaração o operador marca o grupo e o job
   volta CONCLUÍDO com zero linhas, sem aviso nenhum. */
export const SISTEMA_GRUPOS_INDISPONIVEIS: Record<string, string[]> = {
  // RCA FARMA: a origem nao tem o dado. MEDIDO em 14/12/2026 — PessoaFornecedor 0 linhas;
  // ContasAPagar, VendasDuplicatas, Conta, EntradaNF e ContaMovimentacao, todas 0 linhas.
  rcafarma: ["fornecedores", "pagar"],
  gestores: ["pagar"],
  sief: ["receber", "pagar"],
  supermarket: ["receber", "pagar"],
  // PONTTI: o script do setor nao cobre o financeiro; a origem tem as tabelas,
  // mas ninguem mapeou as regras ainda.
  pontti: ["receber", "pagar"],
  // Digisat — o script do setor faz receber, mas o worker ainda não tem o step.
  // Retirar daqui quando o step existir.
  digisat: ["receber", "pagar"],
  // Mercadinho (promovido em 14/09/2026): o script do setor — que é a fonte de verdade —
  // só INSERE categoria, unidade, produto e grupo de tributação. Para ncm, cest,
  // fabricante e cliente ele faz apenas delete/alter, sem INSERT nenhum, e fornecedor
  // não aparece. Confere com o banco do cliente: PESSOA tinha 1 registro, CRECEBER e
  // CPAGAR zero. Migra produto + estoque; o resto fica bloqueado até alguém mapear.
  mercadinho: ["fornecedores", "cliente", "receber", "pagar"],
  // NAVI Vendas / PDV+: a conta_pagar_receber da origem so' tem titulo de RECEBER
  // (positiva_negativa = 1 nas 205 linhas do banco de referencia) e o script do setor
  // tambem so' cobre receber.
  navivendas: ["pagar"],
  // GESTOR PDV: o app nao tem cadastro de fornecedor nem contas a pagar. O receber existe —
  // e' a venda fiado que o cliente ainda nao quitou.
  gestorpdv: ["fornecedores", "pagar"],
  // GESTAO LOJA / GC: a ctaspag existe e tem titulos em aberto, mas ainda nao foi conferida
  // contra relatorio do cliente — migrar dinheiro sem gabarito nao.
  // ATUAL SISTEMAS: a fordoc (contas a pagar) tem 3.052 parcelas e NENHUMA baixa gravada -
  // dt_pagamento e' 0001-01-01 em todas e vr_pago e' zero. E' o historico desde 2021, R$ 12,1
  // milhoes; migrar isso seria cobrar divida ja' paga. Entra com relatorio do cliente.
  atualsistemas: ["pagar"],
  gestaoloja: ["pagar"],
  // DATACAIXA: a CONTAS (receber/pagar do caixa) chegou com tudo baixado no banco de
  // referencia, e o fiado vive na conta corrente. Pagar nao tem o que migrar.
  datacaixatopmaster: ["pagar"],
  // QUICKSYS: o script do setor nao cobre o financeiro — so' cadastro e estoque.
  quicksys: ["receber", "pagar"],
  // SYSON PDV: a contapagar existe no schema mas chegou vazia no banco de referencia, e o
  // script do setor tambem so' cobre o receber (venda a prazo com saldo).
  sysonpdv: ["pagar"],
  // ECF FS: frente de caixa, nao retaguarda. A varredura das 640 colunas das 37 tabelas
  // (03/12/2026) nao achou cliente, fornecedor, estoque nem financeiro — a unica tabela
  // de pessoa e' a comanda_cliente (telefone de delivery) e ela veio vazia. So' produto.
  ecffs: ["fornecedores", "cliente", "receber", "pagar"],
  // NEX: o fiado fica em Debito/Recebiveis, e as duas tabelas vieram vazias no banco de
  // referencia (Credito e' credito de fidelidade, nao titulo). So' o contas a pagar existe.
  nex: ["receber"],
  // SIAC: a SACDUPP (pagar) chegou TODA baixada no dump de referencia e a SACFORN veio vazia,
  // entao o step existe mas nunca rodou sobre titulo de verdade. Liberar quando um cliente
  // com contas a pagar for conferido contra relatorio do proprio SIAC.
  siac: ["pagar"],
  // TORGE: nao existe contas a pagar em nenhuma das fontes (nem no SQLite, nem nos
  // relatorios), e categoria o sistema nao exporta.
  torge: ["pagar"],
  // FACILE (CHS Sistemas), medido em 07/12/2026. NAO basta olhar a tabela CLIENTES: foi feita
  // varredura das 210 tabelas (208 contadas, 89 nao vazias; as 2 que faltam sao externas e o
  // servidor recusa), cruzando RDB$RELATION_FIELDS atras das 208 colunas com CLIENT/CPF/CNPJ/
  // NOME/FONE/FIADO/CONVENIO. Resultado: CLIENTES com ZERO linha; nenhum dos 7.579 cupons
  // identifica comprador (CAIXA.COD_CLIENTE nulo ou zero em TODOS, e NOME_CLIENTE/CNPJ/TELEFONE
  // vazios em todos); ITENS_VENDA.CLIENTE vazio nas 10.686; PGTO_FIADO != 0 em zero cupons;
  // REC_CONTAS, ENCOMENDA e PEDIDO vazias. As candidatas restantes eram outra coisa: VENDEDOR
  // (funcionario), TRANSPORTADORA, FORNECEDOR (migrado) e 6 NFE cujo destinatario e' o proprio
  // emitente. O unico comprador do banco inteiro esta DENTRO do TITULO_REC: uma linha que carrega
  // nome e CNPJ no proprio registro (THOR GRANITOS E MARMORES LTDA, COD_CLIENTE 48 que nao existe
  // em CLIENTES), R$ 3,90 vencida em 2015-07-18 e em aberto. Decisao do operador em 07/12/2026:
  // nao migrar — um PJ de 2015 e uma cobranca de tres reais nao ajudam o lojista e entram no LC
  // como cliente que ele nao reconhece. Ja o CONTAS_PAGAR tem 352 linhas e so' 5 baixas em toda a historia (ultima em
  // 2022-12-14), com 247 das 347 "em aberto" vencendo entre 2016 e 2018 (R$ 152 mil), enquanto
  // a loja vendeu ate 2026-11-30: e o log das notas de compra importadas, nao controle de
  // divida. Decisao do operador em 07/12/2026: nao migrar. Liberar o pagar quando um cliente
  // trouxer relatorio do proprio Facile com as dividas vivas.
  facile: ["cliente", "receber", "pagar"],
  // MEGASYS: CONTAS_PAGAR e CONTAS_PAGAR_DADOS existem com as colunas certas e chegaram com
  // ZERO linha na base de referencia (DROGA MELO, 24/11/2026). Liberar quando um cliente com
  // contas a pagar for conferido contra relatorio do proprio MEGASYS.
  megasys: ["pagar"],
  // ERP RETAGUARDA: CPAGAR, CPPAGAMENTO e CPPAGAMENTO_LOTE existem com as colunas certas e
  // chegaram com ZERO linha na base de referencia (24/11/2026), e nenhum dos dois scripts do setor
  // cobre o financeiro. O RECEBER entra (570 titulos em aberto medidos), mas sem relatorio do
  // cliente para conferir — ver a LIMITACAO no javadoc do ErpRetReceberStep.
  erpretaguarda: ["pagar"],
  // ATX XPERT: a origem TEM as tabelas de fornecedor e de contas a pagar, e as duas chegaram
  // com ZERO linha na base de referencia (03/12/2026). O cliente e' uma conveniencia de posto
  // que so' registra o que vende. CLIENTE (54 entidades) e RECEBER (275 titulos em aberto,
  // R$ 16.985,00) entram, embora o script do setor nao cubra nenhum dos dois.
  atxxpert: ["fornecedores", "pagar"],
  // SYS ALA NAO entra aqui: o pagar fica LIBERADO por decisao do operador em 27/11/2026, que
  // confirmou que a loja tem contas a pagar de verdade. O que ele sabe ao decidir: a origem nao
  // registra NENHUMA baixa de pagar (sys_despesa com 0 linhas, cpagar_status NULL nos 17.289
  // titulos, contra 183.970 baixas no receber), entao o historico inteiro entra como divida em
  // aberto — R$ 12.849.273,01 — e a limpeza do que ja' foi pago sera' feita no LC. O
  // SysAlaPagarStep grava esse aviso no log da migracao, com quantidade e soma.
  // UNIPLUS NAO entra aqui, por decisao do operador em 26/11/2026: receber e pagar ficam
  // LIBERADOS na tela mesmo sem base que exercite o caminho de inclusao (a base de referencia
  // tem 9.963 titulos em aberto e todos sao recebivel de cartao — acao=20, CIELO/CEF MATRIZ —,
  // zero crediario e zero linha com tipo='P'). A LIMITACAO esta no javadoc do UniReceberStep e
  // do UniPagarStep: na PRIMEIRA base com crediario de verdade, conferir a linha que o step loga
  // contra o relatorio do cliente ANTES de entregar.
};

/* ─── Grupos de tabelas ────────────────────────────────────────────────────
   `tables` = chaves enviadas ao worker no campo `tabelas` (CONTRATO).
   `requires` = dependências (ex.: contas a receber exigem clientes).        */
export type GrupoTabela = {
  id: string;
  label: string;
  hint: string;
  tables: string[];
  requires: string[];
};

export const GRUPOS_TABELAS: Record<string, GrupoTabela> = {
  produto: {
    id: "produto", label: "Produtos", hint: "Cadastros principais + tributação",
    tables: ["PRODUTO","UNIDADE","CATEGORIA","SUBCATEGORIA","FABRICANTE","CST","NCM","CEST","GRUPO_TRIBUTACAO"],
    requires: [],
  },
  fornecedores: {
    id: "fornecedores", label: "Fornecedores", hint: "Cadastro de fornecedor",
    tables: ["FORNECEDORES"], requires: [],
  },
  cliente: {
    id: "cliente", label: "Clientes", hint: "Base de cadastro",
    tables: ["CLIENTE"], requires: [],
  },
  estoque: {
    id: "estoque", label: "Estoque", hint: "Saldos e movimentos",
    tables: ["AJUSTE_ESTOQUE","ESTOQUE_SALDO","ESTOQUE"], requires: ["produto"],
  },
  receber: {
    id: "receber", label: "Contas a receber", hint: "Títulos em aberto",
    tables: ["RECEBER"], requires: ["cliente"],
  },
  pagar: {
    id: "pagar", label: "Contas a pagar", hint: "Títulos em aberto",
    tables: ["PAGAR"], requires: ["fornecedores"],
  },
};

/** Ordem de exibição dos grupos, em seções. */
export const SECOES_TABELAS = [
  { titulo: "Cadastros",  grupos: ["produto", "fornecedores", "cliente"] },
  { titulo: "Estoque",    grupos: ["estoque"] },
  { titulo: "Financeiro", grupos: ["receber", "pagar"] },
];

/** Resolve as chaves de tabela a partir dos grupos escolhidos (com dependências). */
export function tabelasDosGrupos(grupos: Iterable<string>): string[] {
  const out = new Set<string>();
  for (const g of grupos) {
    const def = GRUPOS_TABELAS[g];
    if (def) def.tables.forEach((t) => out.add(t));
  }
  return Array.from(out);
}

/* ─── Importador de Excel ─────────────────────────────────────────────────── */
export type CampoExcel = { key: string; label: string; req?: boolean };

export const CAMPOS_PRODUTO: CampoExcel[] = [
  { key: "nome",            label: "Nome do produto", req: true },
  { key: "codigo",          label: "Código (interno do sistema)" },
  { key: "referencia",      label: "Referência" },
  { key: "codigo_barras",   label: "Código de barras (EAN)" },
  { key: "descricao",       label: "Descrição complementar" },
  { key: "ncm",             label: "NCM" },
  { key: "cest",            label: "CEST" },
  { key: "cst",             label: "CST / CSOSN" },
  { key: "cfop",            label: "CFOP (quando não há CST, ele define a tributação)" },
  { key: "pis",             label: "PIS (CST)" },
  { key: "pis_aliquota",    label: "Alíquota PIS (%)" },
  { key: "cofins",          label: "COFINS (CST)" },
  { key: "cofins_aliquota", label: "Alíquota COFINS (%)" },
  // A alíquota de ICMS da saída (produto.trib_icmsaliqsaida). Vem DEPOIS de `cst`, cujo
  // sinônimo exato "cst icms" precisa ganhar a coluna "CST_ICMS" antes de o "contém" daqui
  // alcançá-la pelo "icms" solto. É ela que o GrupoTributacaoStep usa para montar os grupos:
  // sem a coluna, a loja inteira cai num grupo de 0%.
  { key: "icms_aliquota",   label: "Alíquota ICMS (%)" },
  { key: "preco_custo",     label: "Preço de custo" },
  { key: "preco_venda",     label: "Preço de venda" },
  // As unidades de atacado vêm ANTES dos preços 2/3/4 de propósito. No passo "contém" do
  // auto-mapeamento vence o campo que aparece primeiro, e `preco_venda2` tem o sinônimo solto
  // "atacado" — que CONTÉM-casa com o cabeçalho "Unidade Atacado 2" e levaria a coluna da
  // unidade para o campo do preço. O contrário não acontece: nenhum sinônimo de unidade de
  // atacado está contido em "preco atacado".
  // A quantidade mínima tem a MESMA exigência de ordem, por outros dois motivos: o cabeçalho
  // "Qtd Minima Atacado 2" contém "minima" (sinônimo solto de `estoque_minimo`) e contém
  // "quantidade"/"qtd" (sinônimos de `estoque`). Os dois campos vêm depois na lista, então
  // ficar aqui em cima resolve os três conflitos de uma vez.
  { key: "unidade_atacado2", label: "Unidade do preço 2 (atacado — UN, CX, FD…)" },
  { key: "qtd_minima2",      label: "Qtd. mínima do preço 2 (atacado — 0 a 999)" },
  { key: "unidade_atacado3", label: "Unidade do preço 3" },
  { key: "qtd_minima3",      label: "Qtd. mínima do preço 3 (0 a 999)" },
  { key: "unidade_atacado4", label: "Unidade do preço 4" },
  { key: "qtd_minima4",      label: "Qtd. mínima do preço 4 (0 a 999)" },
  { key: "preco_venda2",    label: "Preço de venda 2 (atacado)" },
  { key: "preco_venda3",    label: "Preço de venda 3" },
  { key: "preco_venda4",    label: "Preço de venda 4" },
  // Vem ANTES do estoque de propósito: no passo "contém" do auto-mapeamento vence o campo
  // que aparece primeiro, e cabeçalho como "Localização no Estoque" contém "estoque".
  // Invertendo a ordem, o `estoque` levaria a coluna de localização. O contrário não
  // acontece: "Estoque" e "Estoque Mínimo" não contêm "local".
  // Vem ANTES do estoque pelo mesmo motivo do `local` acima: "Quantidade Tributável" contém
  // "quantidade", que é sinônimo solto de `estoque`. No passo "contém" vence quem aparece
  // primeiro, então estando aqui o estoque não rouba a coluna. O passo "exato" já resolveria
  // o cabeçalho escrito por extenso, mas não resolve "Qtd Tributavel (qTrib)" e parecidos.
  // Par obrigatório da `unidade_tributavel`: ver o aviso na tela e o ExcelProdutoStep.
  { key: "qtd_tributavel",  label: "Quantidade tributável (qTrib — fator por unidade)" },
  { key: "local",           label: "Localização (prateleira, gôndola, corredor)" },
  { key: "estoque",         label: "Estoque (quantidade)" },
  { key: "estoque_minimo",  label: "Estoque mínimo" },
  { key: "estoque_max",     label: "Estoque máximo" },
  // Vem ANTES das duas colunas dedicadas: é UMA coluna só para as duas balanças, com a
  // sigla dizendo qual (CX = checkout, B = etiqueta/MGV). No passo "contém" vence quem
  // aparece primeiro, e cabeçalho como "Produtos Pesáveis" contém "pesa"/"pesado".
  { key: "pesaveis",        label: "Pesáveis — uma coluna só (CX = checkout, B = etiqueta/MGV)" },
  { key: "balanca",         label: "Balança (S/N → pesável + fracionado)" },
  { key: "lerpeso",         label: "Balança checkout (S/N → lê o peso no caixa)" },
  // Antes de `unidade`: no passo "contém" vence quem vem primeiro, e o cabeçalho
  // "Unidade Tributável" CONTÉM "unidade". Invertendo a ordem, o campo da unidade comercial
  // levaria a coluna da tributável. O contrário não acontece: "Unidade" não contém
  // "unidade tributavel".
  { key: "unidade_tributavel", label: "Unidade tributável (uTrib da NF-e — UN, KG…)" },
  { key: "unidade",         label: "Unidade (UN, KG…)" },
  { key: "categoria",       label: "Categoria" },
  { key: "subcategoria",    label: "Subcategoria / subgrupo" },
  { key: "fabricante",      label: "Fabricante / marca" },
  { key: "fornecedor",      label: "Fornecedor (só o nome já serve)" },
  // No FIM de proposito: "origem" e' palavra solta e, mais acima, roubaria cabecalho como
  // "Origem do preco" ou "Sistema de origem" no passo "contem" do auto-mapeamento.
  { key: "origem",          label: "Origem do produto (0 nacional, 1 importado direto…)" },
];

export const CAMPOS_CLIENTE: CampoExcel[] = [
  { key: "codigo",      label: "Código (→ nº cartão)" },
  { key: "nome",        label: "Nome / Razão social", req: true },
  { key: "apelido",     label: "Apelido / Nome fantasia" },
  { key: "cpf_cnpj",    label: "CPF / CNPJ" },
  { key: "tipo",        label: "Tipo pessoa (F/J)" },
  { key: "logradouro",  label: "Logradouro" },
  { key: "numero",      label: "Número" },
  { key: "complemento", label: "Complemento" },
  { key: "referencia",  label: "Referência" },
  { key: "bairro",      label: "Bairro" },
  { key: "cidade",      label: "Cidade" },
  { key: "estado",      label: "Estado (UF)" },
  { key: "cep",         label: "CEP" },
  { key: "telefone",    label: "Telefone" },
  { key: "celular",     label: "Celular (vai em tel_comercial)" },
  { key: "email",       label: "E-mail" },
  { key: "ativo",       label: "Ativo" },
];

export const CAMPOS_RECEBER: CampoExcel[] = [
  { key: "cliente_codigo", label: "Código do cliente (liga por nº cartão)" },
  { key: "cliente_nome",   label: "Nome do cliente (liga por nome)" },
  { key: "documento",      label: "Documento / nº doc" },
  { key: "parcela",        label: "Parcela" },
  /* Lançamento vem ANTES de emissão para reivindicar a coluna dele no auto-mapeamento:
     "DATA_EMISSAO" e "DATA_LANCAMENTO" são vizinhas e dividem o prefixo. */
  { key: "lancamento",     label: "Lançamento (quando a planilha separa de emissão)" },
  { key: "emissao",        label: "Emissão" },
  { key: "vencimento",     label: "Vencimento" },
  { key: "valor",          label: "Valor", req: true },
  { key: "obs",            label: "Observação" },
];

/**
 * Fornecedor tem o mesmo relatório do cliente na maioria dos sistemas — no MEU ERP Online é
 * literalmente o mesmo layout, só muda o filtro. Por isso os campos espelham os do cliente.
 */
export const CAMPOS_FORNECEDOR: CampoExcel[] = [
  { key: "codigo",      label: "Código (fica na observação e liga o contas a pagar)" },
  { key: "nome",        label: "Nome / Razão social", req: true },
  { key: "apelido",     label: "Apelido / Nome fantasia" },
  { key: "cpf_cnpj",    label: "CPF / CNPJ" },
  { key: "ie",          label: "Inscrição estadual" },
  { key: "logradouro",  label: "Logradouro" },
  { key: "numero",      label: "Número" },
  { key: "complemento", label: "Complemento" },
  { key: "referencia",  label: "Referência" },
  { key: "bairro",      label: "Bairro" },
  { key: "cidade",      label: "Cidade" },
  { key: "estado",      label: "Estado (UF)" },
  { key: "cep",         label: "CEP" },
  { key: "telefone",    label: "Telefone" },
  { key: "celular",     label: "Celular" },
  { key: "email",       label: "E-mail" },
];

export const CAMPOS_PAGAR: CampoExcel[] = [
  { key: "fornecedor_codigo", label: "Código do fornecedor (liga pelo código da origem)" },
  { key: "fornecedor_nome",   label: "Nome do fornecedor (liga por nome)" },
  { key: "documento",         label: "Documento / nº doc" },
  { key: "parcela",           label: "Parcela" },
  /* Ver a nota em CAMPOS_RECEBER: lançamento antes de emissão por causa do automap. */
  { key: "lancamento",        label: "Lançamento (quando a planilha separa de emissão)" },
  { key: "emissao",           label: "Emissão" },
  { key: "competencia",       label: "Competência" },
  { key: "vencimento",        label: "Vencimento" },
  { key: "valor",             label: "Valor em aberto", req: true },
  { key: "obs",               label: "Observação" },
];

/**
 * As tabelinhas de apoio: não são cadastro, são o de-para que o cadastro referencia por
 * código. Entram na tela como mais dois blocos de upload, mas **não viram entidade no
 * JSON** — são resolvidas no portal (ver `aplicarApoio` em `lib/planilha.ts`).
 */
export const ABAS_APOIO = ["categoria", "cidade"] as const;

export type AbaExcel = "produto" | "cliente" | "fornecedor" | "receber" | "pagar"
                     | (typeof ABAS_APOIO)[number];

/** A aba é tabela de apoio (e não um cadastro que vira registros)? */
export function ehAbaApoio(aba: AbaExcel): boolean {
  return (ABAS_APOIO as readonly string[]).includes(aba);
}

/* Campos das tabelas de apoio: só o que a ligação precisa. O resto da planilha é ignorado
   — CATEGORIAS costuma trazer preço, que não entra (é referência interna da origem). */
export const CAMPOS_CATEGORIA: CampoExcel[] = [
  { key: "codigo", label: "Código (o que o produto referencia)", req: true },
  { key: "nome",   label: "Nome da categoria", req: true },
];

export const CAMPOS_CIDADE: CampoExcel[] = [
  { key: "codigo", label: "Código (o que o cliente referencia)", req: true },
  { key: "nome",   label: "Nome da cidade", req: true },
  { key: "ibge",   label: "Código IBGE (de onde sai a UF, se não houver coluna de UF)" },
  { key: "uf",     label: "UF" },
];

export const ABAS_EXCEL: { key: AbaExcel; label: string; emoji: string; campos: CampoExcel[]; obrigatoria: boolean }[] = [
  { key: "produto", label: "Produtos",          emoji: "🧴", campos: CAMPOS_PRODUTO, obrigatoria: true  },
  { key: "cliente", label: "Clientes",          emoji: "👤", campos: CAMPOS_CLIENTE, obrigatoria: false },
  { key: "fornecedor", label: "Fornecedores",   emoji: "🚚", campos: CAMPOS_FORNECEDOR, obrigatoria: false },
  { key: "receber", label: "Contas a receber",  emoji: "💰", campos: CAMPOS_RECEBER, obrigatoria: false },
  { key: "pagar",   label: "Contas a pagar",    emoji: "🧾", campos: CAMPOS_PAGAR,   obrigatoria: false },
  // ── Tabelas de apoio: o cadastro acima referencia estas por código ──
  { key: "categoria", label: "Categorias (de-para)", emoji: "🏷️", campos: CAMPOS_CATEGORIA, obrigatoria: false },
  { key: "cidade",    label: "Cidades (de-para)",    emoji: "📍", campos: CAMPOS_CIDADE,    obrigatoria: false },
];

/* Sinônimos de cabeçalho para o auto-mapeamento das colunas da planilha. */
export const SINONIMOS_EXCEL: Record<AbaExcel, Record<string, string[]>> = {
  categoria: {
    codigo: ["codigo", "cod", "id", "codigo categoria", "cod categoria"],
    nome:   ["nome", "descricao", "categoria", "grupo", "nome categoria"],
  },
  cidade: {
    codigo: ["codigo", "cod", "id", "codigo cidade", "cod cidade"],
    nome:   ["cidade", "municipio", "nome", "descricao", "nome cidade"],
    ibge:   ["ibge", "codigo ibge", "cod ibge", "cod municipio ibge"],
    uf:     ["uf", "estado", "sigla uf"],
  },
  produto: {
    nome: ["nome", "descricao", "produto", "descricao do produto"],
    codigo: ["codigo", "cod", "cod interno", "codigo interno"],
    referencia: ["referencia", "ref"],
    /* "codigo ean"/"cod ean" precisam ser EXATOS: o campo `codigo` vem antes na lista e o
       sinônimo "codigo" casaria por "contém" dentro de "Código EAN", levando o código de
       barras para o campo do código interno. */
    codigo_barras: ["codigo ean", "cod ean", "codigo de barras", "codigo de barra",
                    "codigo barras", "cod barras", "barras", "ean", "gtin"],
    descricao: ["descricao complementar", "complemento"],
    ncm: ["ncm", "nbm"],
    cest: ["cest"],
    // "cst icms" vem antes de propósito: relatório que detalha os quatro impostos (o DIGISAT
    // exporta CST IPI, CST PIS, CST COFINS e CST ICMS) casava o PRIMEIRO "cst" do cabeçalho, e
    // o produto nascia com a situação tributária do IPI no lugar da do ICMS.
    cst: ["cst icms", "csosn", "cst", "situacao tributaria"],
    cfop: ["cfop", "cfop saida", "natureza operacao"],
    // O normalizador tira o "%", então "% PIS" vira "pis" e disputava o campo com "CST PIS".
    // O CST vem primeiro no cabeçalho e é o que o campo guarda; a alíquota fica com o "%".
    pis: ["cst pis", "pis"],
    pis_aliquota: ["aliquota pis", "aliq pis", "pis"],
    cofins: ["cst cofins", "cofins"],
    cofins_aliquota: ["aliquota cofins", "aliq cofins", "cofins"],
    icms_aliquota: ["aliquota icms", "aliq icms", "percentual icms", "icms percent",
                    "aliquota icms saida", "icms"],
    preco_custo: ["preco custo", "preco de custo", "custo", "preco compra"],
    /* "precovenda" sem espaço é sinônimo EXATO de propósito: a exportação do KITANDA
       KAZUHIRO (03/12/2026) tem PRECOREP, ULTPRECO, PRECOMEDIO, PRECOVENDA, PRECODOLAR e
       PRECOATACADO lado a lado, e o sinônimo genérico "preco" casava por "contém" com a
       PRIMEIRA delas — a PRECOREP, que está VAZIA nas 3.842 linhas. A loja inteira entraria
       valendo zero, enquanto a PRECOVENDA (3.830 preenchidas) ficava de fora. O passo exato
       roda antes do "contém" e resolve. Mesma armadilha de `valor` x `valor parcela`. */
    preco_venda: ["precovenda", "preco venda", "preco de venda", "valor venda", "preco 1",
                  "preco", "venda"],
    // As quatro tabelas de preço do LC (config.estoque_nome_tab_preco1..4). O sinônimo
    // numerado precisa existir para TODAS: o passo "exato" roda antes do "contém", e é
    // só ele que impede `preco_venda` (sinônimo "preco") de tomar a coluna "Preço 3".
    preco_venda2: ["preco venda 2", "preco venda2", "preco 2", "preco2", "venda 2",
                   "tabela 2", "tabela preco 2", "atacado", "preco atacado"],
    preco_venda3: ["preco venda 3", "preco venda3", "preco 3", "preco3", "venda 3",
                   "tabela 3", "tabela preco 3"],
    preco_venda4: ["preco venda 4", "preco venda4", "preco 4", "preco4", "venda 4",
                   "tabela 4", "tabela preco 4"],
    /* A unidade em que cada tabela de preço é vendida (produto.id_unidadeatacado2..4 no LC).
       Vem como sigla — "UN", "CX", "FD" — e resolve na MESMA tabela `unidade` do campo
       `unidade`, então "UN" da coluna de atacado e "UN" da coluna de unidade são a mesma
       linha, não duas. O sinônimo NUMERADO precisa existir para as três: o passo "exato"
       roda antes do "contém" e é só ele que impede a coluna "Unidade Atacado 3" de ser
       capturada por `unidade_atacado2` (cujo último sinônimo é "unidade atacado" solto, para
       a planilha que traz UMA coluna só de atacado). */
    unidade_atacado2: ["unidade atacado 2", "unidade atacado2", "un atacado 2", "und atacado 2",
                       "unidade preco 2", "unidade venda 2", "unidade tabela 2",
                       "unidade de atacado", "unidade atacado"],
    unidade_atacado3: ["unidade atacado 3", "unidade atacado3", "un atacado 3", "und atacado 3",
                       "unidade preco 3", "unidade venda 3", "unidade tabela 3"],
    unidade_atacado4: ["unidade atacado 4", "unidade atacado4", "un atacado 4", "und atacado 4",
                       "unidade preco 4", "unidade venda 4", "unidade tabela 4"],
    /* A partir de quantas unidades o preço daquela tabela passa a valer
       (produto.qtd_minimapv2..4). Inteiro de 0 a 999 — acima disso não é quantidade mínima de
       atacado, é erro de digitação, e o worker corta. Mesma regra do sinônimo numerado das
       unidades: sem o exato, "Qtd Minima Atacado 3" cairia em `qtd_minima2`, cujo último
       sinônimo é solto para a planilha que traz uma coluna só. */
    qtd_minima2: ["qtd minima 2", "quantidade minima 2", "qtd min 2", "minimo atacado 2",
                  "qtd minima atacado 2", "quantidade minima atacado 2",
                  "qtd minima atacado", "quantidade minima atacado", "minimo atacado"],
    qtd_minima3: ["qtd minima 3", "quantidade minima 3", "qtd min 3", "minimo atacado 3",
                  "qtd minima atacado 3", "quantidade minima atacado 3"],
    qtd_minima4: ["qtd minima 4", "quantidade minima 4", "qtd min 4", "minimo atacado 4",
                  "qtd minima atacado 4", "quantidade minima atacado 4"],
    /* Onde o produto fica na loja. O sinônimo EXATO "local de estoque" é o que importa:
       esse cabeçalho é o mais comum para este campo e contém "estoque" — sem o exato, o
       passo "contém" entregaria a coluna para o campo `estoque` e o saldo viraria texto de
       prateleira. Mesma armadilha de `estoque` x `estoque_minimo` e de `valor` x
       `valor parcela`. "setor" fica de fora de propósito: já é sinônimo de `categoria`. */
    local: ["local", "localizacao", "local de estoque", "local estoque",
            "localizacao do produto", "local do produto", "localizacao no estoque",
            "prateleira", "gondola", "corredor", "posicao", "endereco",
            "endereco do produto", "deposito", "armazem"],
    estoque: ["estoque", "quantidade em estoque", "quantidade", "qtde", "saldo"],
    // Os dois precisam de sinonimo EXATO: o auto-mapeamento casa o exato antes do "contem",
    // e sem isso "Estoque Minimo" era reivindicado por `estoque` e o minimo virava saldo.
    estoque_minimo: ["estoque minimo", "est minimo", "estoque min", "minimo", "minima"],
    estoque_max: ["estoque maximo", "est maximo", "estoque max", "maximo", "maxima"],
    /* As duas balanças são colunas vizinhas e as duas falam de peso. Sem o nome exato de
       cada uma, "balanca" casa por "contém" dentro de "Balança CheckOut" e o campo da
       balança do setor fica com a coluna do caixa (medido no CPLUG: "Produto Pesado" com
       154 Sim | "Balança CheckOut" com 42). O passo exato roda antes e resolve. */
    /* Uma coluna so' para as duas (KITANDA KAZUHIRO, 03/12/2026): 226 "CX" e 189 "B" em
       3.842 produtos. "pesavel" NÃO entra aqui — é sinônimo exato de `balanca` e roubaria
       a coluna de quem manda S/N numa coluna só. */
    pesaveis: ["pesaveis", "pesavel cx b", "pesaveis cx b", "tipo balanca",
               "tipo de balanca", "balanca tipo", "tipo pesavel"],
    balanca: ["produto pesado", "pesado", "balanca", "pesavel"],
    lerpeso: ["balanca checkout", "balanca check out", "checkout", "check out",
              "ler peso", "lerpeso", "le o peso", "balanca caixa", "pesa no caixa"],
    /* Precisa do sinônimo EXATO: "Unidade Tributável" contém "unidade", e sem o exato o
       passo "contém" entregaria a coluna ao campo `unidade`. Mesma armadilha de
       `estoque` x `estoque_minimo`, `valor` x `valor parcela` e `local` x `local de estoque`. */
    unidade_tributavel: ["unidade tributavel", "unid tributavel", "unidade trib",
                         "unidade tributaria", "utrib", "u trib", "unidade fiscal"],
    /* Nenhum sinônimo SOLTO aqui ("qtd", "quantidade", "fator" sozinhos). Todos são
       compostos de propósito: solto, "qtd" casaria por "contém" com "Qtd Minima Atacado 2"
       e a quantidade tributável levaria a mínima do atacado — o inverso da armadilha que o
       comentário de `qtd_minima2` descreve. */
    qtd_tributavel: ["quantidade tributavel", "qtd tributavel", "qtde tributavel",
                     "quantidade trib", "qtd trib", "qtrib", "q trib",
                     "fator unidade", "fator de unidade", "fator conversao",
                     "fator de conversao", "fator tributavel"],
    unidade: ["unidade", "unid", "un"],
    categoria: ["categoria", "grupo de mercadoria", "grupo", "setor"],
    subcategoria: ["subcategoria", "subgrupo", "sub grupo", "sub categoria", "familia"],
    fabricante: ["fabricante", "marca"],
    origem: ["origem", "origem produto", "origem mercadoria", "cst origem"],
    fornecedor: ["fornecedor", "nome fornecedor", "razao fornecedor"],
  },
  cliente: {
    codigo: ["codigo", "cod", "cartao"],
    nome: ["nome", "razao social", "cliente", "razao"],
    apelido: ["apelido", "fantasia", "nome fantasia"],
    cpf_cnpj: ["cnpj cpf", "cpf cnpj", "cpf", "cnpj", "cpf/cnpj", "documento"],
    tipo: ["tipo", "pessoa", "f/j"],
    logradouro: ["logradouro", "endereco", "rua"],
    numero: ["numero", "num", "nro"],
    complemento: ["complemento"],
    referencia: ["referencia", "ponto de referencia"],
    bairro: ["bairro"],
    cidade: ["cidade", "municipio"],
    estado: ["estado", "uf"],
    cep: ["cep"],
    // "celular" saiu daqui quando o campo proprio nasceu: no cadastro do BLING so' 44 dos
    // 295 contatos tem Fone e 165 tem Celular — juntar os dois perdia o segundo numero.
    telefone: ["telefone", "fone", "tel"],
    celular: ["celular", "whatsapp", "cel"],
    email: ["email", "e-mail"],
    ativo: ["ativo", "situacao"],
  },
  fornecedor: {
    codigo: ["codigo", "cod", "cod fornecedor", "codigo fornecedor"],
    nome: ["nome", "razao social", "fornecedor", "razao", "fornecedores"],
    apelido: ["apelido", "fantasia", "nome fantasia"],
    cpf_cnpj: ["cnpj cpf", "cpf cnpj", "cnpj", "cpf", "cpf/cnpj", "documento"],
    ie: ["inscricao estadual", "ie", "insc estadual", "insc estadual"],
    logradouro: ["logradouro", "endereco", "rua"],
    numero: ["numero", "num", "nro"],
    complemento: ["complemento"],
    referencia: ["referencia", "ponto de referencia"],
    bairro: ["bairro", "bairro distrito"],
    cidade: ["cidade", "municipio", "contato"],
    estado: ["estado", "uf"],
    cep: ["cep"],
    telefone: ["telefone", "fone", "tel"],
    celular: ["celular", "whatsapp"],
    email: ["email", "e-mail"],
  },
  receber: {
    // "Cliente/Fornecedor" vem como "7768 - FULANO": o portal separa código e nome.
    cliente_codigo: ["cliente fornecedor", "codigo cliente", "cod cliente", "cartao"],
    cliente_nome: ["cliente", "nome cliente", "nome"],
    documento: ["codigo", "documento", "doc", "nf", "titulo"],
    parcela: ["parcela"],
    /* "lancamento" saiu dos sinonimos de emissao e ganhou campo proprio: a planilha do
       CG7 (solicitacao 5310) traz DATA_EMISSAO e DATA_LANCAMENTO como colunas vizinhas,
       e sem campo para a segunda o worker repetia a emissao nas tres datas do titulo. */
    lancamento: ["data lancamento", "data de lancamento", "lancamento", "lanc"],
    emissao: ["data emissao", "data de emissao", "emissao"],
    vencimento: ["vencimento", "data vencimento", "venc"],
    // O que entra no LC é o SALDO ("Pend R$"), não a base nem o já pago.
    // "valor parcela" vem como sinônimo EXATO e na frente: sem ele o campo `parcela`
    // reivindicava a coluna VALOR_PARCELA por "contém", e o `valor` ficava com a coluna
    // seguinte — VALOR_DESCONTO, que é zero. Os títulos entrariam no LC valendo nada.
    valor: ["valor parcela", "valor do titulo", "pend r", "pendente", "valor em aberto",
            "saldo", "valor", "vlr", "total"],
    obs: ["descricao", "obs", "observacao", "historico"],
  },
  pagar: {
    // "codigo" sozinho NAO entra aqui: no relatorio ele e' o numero do titulo ("18-6-1"),
    // nao o do fornecedor — quem fica com ele e' o documento.
    fornecedor_codigo: ["cliente fornecedor", "codigo fornecedor", "cod fornecedor"],
    fornecedor_nome: ["fornecedor", "nome fornecedor", "nome", "favorecido", "credor"],
    documento: ["codigo", "documento", "doc", "nf", "titulo"],
    parcela: ["parcela"],
    lancamento: ["data lancamento", "data de lancamento", "lancamento", "lanc"],
    emissao: ["data emissao", "data de emissao", "emissao"],
    competencia: ["data competencia", "data de competencia", "competencia"],
    vencimento: ["vencimento", "data vencimento", "venc"],
    valor: ["valor parcela", "valor do titulo", "pend r", "pendente", "valor em aberto",
            "saldo", "valor", "vlr", "total"],
    obs: ["descricao", "obs", "observacao", "historico"],
  },
};

/** Normaliza texto (sem acento/caixa/pontuação) — usado na busca e no auto-mapeamento. */
export function normalizarTexto(s: string): string {
  return s
    .normalize("NFD").replace(new RegExp("[\u0300-\u036f]", "g"), "")
    .toLowerCase().replace(/[^a-z0-9 ]/g, " ").replace(/\s+/g, " ").trim();
}

/** Mesmo normalizador, nome histórico usado pelo auto-mapeamento do Excel. */
export const normalizarCabecalho = normalizarTexto;

/**
 * Auto-mapeia colunas da planilha → campos do LC.
 * Casa por igualdade exata do sinônimo primeiro; depois por "contém".
 */
/**
 * O "contém" do passo 2, com uma trava para sinônimo curto.
 *
 * Sinônimo de até 4 letras dentro de uma palavra maior quase sempre é coincidência, e o
 * estrago é mudo. MEDIDO na planilha do KITANDA KAZUHIRO (03/12/2026): o cabeçalho
 * `QTDEANT` (quantidade anterior, zero em todas as 3.842 linhas) contém **"ean"** e levava
 * o campo do código de barras — enquanto a coluna com 3.337 GTIN de verdade ficava de fora.
 *
 * A trava: sinônimo curto só casa no COMEÇO do cabeçalho ("EAN13" continua valendo) ou como
 * palavra inteira ("Código EAN"). Sinônimo de 5 letras para cima segue casando em qualquer
 * posição, como sempre.
 */
function contem(cabecalho: string, sinonimo: string): boolean {
  if (!cabecalho.includes(sinonimo)) return false;
  if (sinonimo.length > 4 || sinonimo.includes(" ")) return true;
  const escapado = sinonimo.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  return new RegExp(`(^|[^a-z0-9])${escapado}([^a-z0-9]|$)`).test(cabecalho)
      || new RegExp(`^${escapado}`).test(cabecalho);
}

export function autoMapearColunas(cabecalhos: string[], aba: AbaExcel): Record<string, string> {
  const campos = ABAS_EXCEL.find((a) => a.key === aba)!.campos;
  const syn = SINONIMOS_EXCEL[aba];
  const heads = cabecalhos.map((h) => ({ raw: h, norm: normalizarTexto(h) }));
  const usados = new Set<string>();
  const mapa: Record<string, string> = {};

  for (const passo of ["exato", "contem"] as const) {
    for (const campo of campos) {
      if (mapa[campo.key]) continue;
      const alvos = (syn[campo.key] ?? [campo.key]).map(normalizarTexto);
      const achado = heads.find(
        (h) => !usados.has(h.raw) &&
          (passo === "exato" ? alvos.includes(h.norm) : alvos.some((a) => contem(h.norm, a))),
      );
      if (achado) { mapa[campo.key] = achado.raw; usados.add(achado.raw); }
    }
  }
  return mapa;
}

/* ─── Fallback de estados ──────────────────────────────────────────────────
   Mesma lista usada por app/page.tsx: garante que a tela funcione mesmo com o
   worker fora do ar (o /api/estados responde 500 quando o worker esta parado). */
export type EstadoFallback = { id: number; uf: string; nome: string; iduf: string };

export const ESTADOS_DEFAULT: EstadoFallback[] = [
  { id: 1,  uf: "AM", nome: "AMAZONAS",            iduf: "13" },
  { id: 2,  uf: "AP", nome: "AMAPA",               iduf: "16" },
  { id: 3,  uf: "AC", nome: "ACRE",                iduf: "12" },
  { id: 4,  uf: "AL", nome: "ALAGOAS",             iduf: "27" },
  { id: 5,  uf: "BA", nome: "BAHIA",               iduf: "29" },
  { id: 6,  uf: "CE", nome: "CEARA",               iduf: "23" },
  { id: 7,  uf: "DF", nome: "DISTRITO FEDERAL",    iduf: "53" },
  { id: 8,  uf: "ES", nome: "ESPIRITO SANTO",      iduf: "32" },
  { id: 9,  uf: "GO", nome: "GOIAS",               iduf: "52" },
  { id: 10, uf: "MA", nome: "MARANHAO",            iduf: "21" },
  { id: 11, uf: "MG", nome: "MINAS GERAIS",        iduf: "31" },
  { id: 12, uf: "MS", nome: "MATO GROSSO DO SUL",  iduf: "50" },
  { id: 13, uf: "MT", nome: "MATO GROSSO",         iduf: "51" },
  { id: 14, uf: "PA", nome: "PARA",                iduf: "15" },
  { id: 15, uf: "PB", nome: "PARAIBA",             iduf: "25" },
  { id: 16, uf: "PE", nome: "PERNAMBUCO",          iduf: "26" },
  { id: 17, uf: "PR", nome: "PARANA",              iduf: "41" },
  { id: 18, uf: "PI", nome: "PIAUI",               iduf: "22" },
  { id: 19, uf: "RJ", nome: "RIO DE JANEIRO",      iduf: "33" },
  { id: 20, uf: "RN", nome: "RIO GRANDE DO NORTE", iduf: "24" },
  { id: 21, uf: "RS", nome: "RIO GRANDE DO SUL",   iduf: "43" },
  { id: 22, uf: "RO", nome: "RONDONIA",            iduf: "11" },
  { id: 23, uf: "RR", nome: "RORAIMA",             iduf: "14" },
  { id: 24, uf: "SP", nome: "SAO PAULO",           iduf: "35" },
  { id: 25, uf: "SE", nome: "SERGIPE",             iduf: "28" },
  { id: 26, uf: "SC", nome: "SANTA CATARINA",      iduf: "42" },
  { id: 27, uf: "TO", nome: "TOCANTINS",           iduf: "17" },
  { id: 28, uf: "EX", nome: "EXTERIOR",            iduf: "99" },
];
