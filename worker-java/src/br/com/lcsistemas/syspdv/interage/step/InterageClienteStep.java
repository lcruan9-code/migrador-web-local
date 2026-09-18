package br.com.lcsistemas.syspdv.interage.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * INTERAGE {@code TABCLI} → {@code lc_sistemas.cliente}
 *
 * <p><b>Mapeamento do script</b> ({@code 3 - Scrip INTERAGE.txt}, bloco do cliente):
 * <pre>
 * nome           ← NOMCLI
 * razao_social   ← CHAR_LENGTH(CGC) &lt;= 14 ? '' : UPPER(NOMCLI)
 *                  (e depois: razao_social = UPPER(nome) quando vazia e tipo = 'J')
 * apelido_adi    ← FANCLI            nascimento_adi ← DATE(DTNASC)
 * endereco       ← ENDCLI            numero  ← NRENDCLI       bairro ← BAICLI      cep ← CEP
 * obs            ← 'FONE-1 :…\nFONE-2 :…\nFAX :…\nCONTATO :…\nMIGRACAO INTEGARE'
 * email_adi      ← EMAIL             cpf_cnpj ← CGC
 * ie             ← CGC contém '/' ? INSCEST : ''      (documento formatado de CNPJ)
 * rg             ← CGC não contém '/' ? INSCEST : ''  (mesma coluna serve os dois na origem)
 * referencia     ← PONTOREF          pai_adi ← NMPAI          mae_adi ← NMMAE
 * tipo           ← FISJUR            id_pais ← 34   id_clientecanal ← 0   id_empresa ← 1
 * id_cidade / id_cidade2 / id_estado / id_estado2 ← cidade por NOME + UF, padrão do portal
 *                  para quem não casa (o script usa Abaetetuba/PA fixo; aqui vem do job)
 * </pre>
 *
 * <p><b>Além do script (regra fixa da casa, memória §4):</b> {@code telefone ← FONE1},
 * {@code tel_comercial ← FONE2} e {@code fax ← FAX} nos campos próprios via
 * {@code limparTelefone(x,14)}. A {@code obs} no formato do script continua (é o que o gabarito
 * mostra gravado), mas como histórico — nunca como único lugar do telefone.
 *
 * <p><b>Do gabarito:</b> {@code numero_cartao ← CODCARD} (o gabarito mostra a coluna preenchida
 * em 100% dos clientes; o script não a seleciona).
 *
 * <p><b>O cliente "CONSUMIDOR" não migra</b> — o script faz
 * {@code DELETE FROM tabcli WHERE nomcli = 'CONSUMIDOR'}, e é regra fixa da casa não trazer o
 * cliente de balcão: o LC já tem o seu. Filtro com {@code UPPER(TRIM(...))} porque no Firebird a
 * comparação é sensível a maiúsculas (memória §3.1).
 *
 * <p><b>Ids explícitos do script.</b> O script insere {@code cliente.id = CODCLI} (com
 * {@code 1→3} e {@code 2→4} para não bater nos dois clientes fixos) e o receber usa esse mesmo
 * código como {@code id_cliente}. Aqui o id vem do banco (chave gerada) e o vínculo fica no
 * mapa {@code mapaClienteInterage} ({@code CODCLI} sem zeros à esquerda → id) — evita colisão
 * com os fixos e com CODCLI não numérico. {@code ctx.setMapaCliente()} recebe a versão de chave
 * inteira, para o framework compartilhado.
 *
 * <p><b>Não setado de propósito:</b> {@code ie_indicador}, {@code limite_credito},
 * {@code tabela_preco}, {@code data_cadastro} e os placeholders de filiação/avalista — todos com
 * default no {@code AjusteGeralStep} compartilhado, exatamente com os valores do gabarito.
 */
public class InterageClienteStep extends InterageStepBase {

    @Override public String getNome() { return "ClienteStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.cliente WHERE id > 2");
        execIgnore(my, "ALTER TABLE lc_sistemas.cliente AUTO_INCREMENT = 3", "reset AI cliente");

        Map<String, int[]> cidades;
        try {
            cidades = carregarCidadesPorNome(my);
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro carregando cidades: " + e.getMessage(), e);
        }
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<String, Integer>  mapaPorCodigo = new HashMap<String, Integer>();
        Map<Integer, Integer> mapaPorInt    = new HashMap<Integer, Integer>();

        boolean somenteAtivos = ctx.getConfig().isSomenteClientesAtivos();
        int ins = 0, ign = 0, err = 0, balcao = 0, inativos = 0, doContato = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = fb.createStatement();
            // O INTERAGE marca registro excluido com RGEVENTO='3' — e' assim no produto,
            // e o Ruan confirmou que o cliente deve seguir o mesmo padrao. Mas o script
            // legado nao toca nisso no cliente, entao a coluna e' SONDADA em vez de
            // assumida: se esta base nao marcar cliente, o filtro nao se aplica e o log
            // diz por que — trazer demais e' o lado seguro do erro.
            java.util.Set<String> colsCli = probeColumns(fb, "TABCLI");
            String colEvento = pick(colsCli, "rgevento", "situacao", "inativo", "ativo");
            String selRgevento = (colEvento != null ? colEvento : "CAST(NULL AS VARCHAR(2))")
                               + " AS RGEVENTO_CLI";
            if (colEvento == null) {
                LOG.warning("[InterageClienteStep] TABCLI nao tem coluna de situacao "
                    + "(procurei rgevento/situacao/inativo/ativo) — esta base nao marca cliente "
                    + "inativo, entao TODOS entram" + (somenteAtivos ? ", apesar do filtro pedido." : "."));
            } else {
                LOG.info("[InterageClienteStep] Clientes: " + (somenteAtivos
                    ? "somente ATIVOS — inativos (" + colEvento + "='3') NAO entram no .sql."
                    : "TODOS — inativos entram marcados como inativos."));
            }
            rs = st.executeQuery(
                "SELECT CODCLI, NOMCLI, FANCLI, DTNASC, ENDCLI, NRENDCLI, BAICLI, CEP, "
                + "CIDADE, UF, FONE1, FONE2, FAX, EMAIL, CONTATO, CGC, INSCEST, PONTOREF, "
                + "NMPAI, NMMAE, FISJUR, CODCARD, " + selRgevento + " "
                + "FROM TABCLI WHERE CHAR_LENGTH(TRIM(NOMCLI)) >= 1 "
                + "ORDER BY CODCLI");

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.cliente("
                + "nome, razao_social, apelido_adi, nascimento_adi, endereco, numero, bairro, cep, "
                + "referencia, telefone, tel_comercial, fax, obs, email_adi, cpf_cnpj, ie, rg, "
                + "pai_adi, mae_adi, numero_cartao, tipo, ativo, "
                + "id_cidade, id_cidade2, id_estado, id_estado2, id_pais, id_clientecanal, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,"
                + ID_PAIS + ",0," + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                String codcli = txt(rs, "CODCLI");
                String nome = txt(rs, "NOMCLI");
                if (nome.isEmpty()) { ign++; continue; }

                // Cliente de balcão não migra (script: DELETE ... WHERE nomcli = 'CONSUMIDOR')
                if ("CONSUMIDOR".equals(nome.toUpperCase())) { balcao++; ign++; continue; }

                // Mesmo criterio do produto: RGEVENTO='3' e' registro excluido na origem.
                // Com o filtro ligado ele nem chega ao .sql; sem o filtro, chega marcado.
                boolean inativo = "3".equals(txt(rs, "RGEVENTO_CLI"));
                if (inativo) inativos++;
                if (inativo && somenteAtivos) { ign++; continue; }

                String cgc = txt(rs, "CGC");
                String inscest = txt(rs, "INSCEST");
                boolean pj = cgc.indexOf('/') >= 0;          // documento de CNPJ vem formatado
                String fisjur = txt(rs, "FISJUR");
                String tipo = fisjur.isEmpty() ? (pj ? "J" : "F") : fisjur.toUpperCase();

                String razaoSocial = (cgc.length() <= 14) ? "" : nome.toUpperCase();
                if (razaoSocial.isEmpty() && "J".equals(tipo)) razaoSocial = nome.toUpperCase();

                String fone1 = txt(rs, "FONE1");
                String fone2 = txt(rs, "FONE2");
                String fax = txt(rs, "FAX");
                String contato = txt(rs, "CONTATO");

                // O destino tem duas colunas de telefone e a origem tem tres lugares onde o
                // numero pode estar. Com o mapeamento fixo (FONE1->telefone, FONE2->comercial),
                // quem so' tinha o segundo preenchido ficava com o cadastro SEM telefone, e
                // quem tinha o numero no CONTATO ficava sem os dois — o telefone aparecia so'
                // na obs, que e' onde ninguem procura. Agora vale o primeiro que existir.
                String telefone     = primeiroFone(14, fone1, fone2);
                String telComercial = primeiroFone(25, fone2, fone1);
                if (telComercial.equals(telefone)) telComercial = "";
                if (telefone.isEmpty()) {
                    // Ultimo recurso: o CONTATO e' texto livre ("MARIA 99999-1234"), entao so'
                    // conta quando sobra numero de telefone de verdade.
                    telefone = foneDeTextoLivre(contato, 14);
                    if (!telefone.isEmpty()) doContato++;
                }

                int[] ce = resolverCidade(cidades, txt(rs, "CIDADE"), txt(rs, "UF"),
                                          cidadeDef, estadoDef);
                Date nascimento = safeGetDate(rs, "DTNASC");

                try {
                    pst.setString(1, fit(nome, 80));
                    pst.setString(2, fit(razaoSocial, 80));
                    pst.setString(3, fit(txt(rs, "FANCLI"), 20));           // apelido_adi
                    setDataOrNull(pst, 4, nascimento);
                    pst.setString(5, fit(txt(rs, "ENDCLI"), 80));
                    pst.setString(6, fit(txt(rs, "NRENDCLI"), 10));         // numero
                    pst.setString(7, fit(txt(rs, "BAICLI"), 45));
                    pst.setString(8, fit(txt(rs, "CEP"), 15));
                    pst.setString(9, fit(txt(rs, "PONTOREF"), 80));         // referencia
                    pst.setString(10, telefone);                           // telefone
                    pst.setString(11, telComercial);                       // tel_comercial
                    pst.setString(12, limparTelefone(fax, 14));             // fax
                    pst.setString(13, fit(obsCliente(fone1, fone2, fax, contato), 100));
                    pst.setString(14, fit(txt(rs, "EMAIL"), 100));          // email_adi
                    pst.setString(15, fit(cgc, 19));                        // cpf_cnpj
                    pst.setString(16, fit(pj ? inscest : "", 20));          // ie
                    pst.setString(17, fit(pj ? "" : inscest, 17));          // rg
                    pst.setString(18, fit(txt(rs, "NMPAI"), 100));
                    pst.setString(19, fit(txt(rs, "NMMAE"), 100));
                    pst.setString(20, fit(txt(rs, "CODCARD"), 20));         // numero_cartao
                    pst.setString(21, fit(tipo, 1));
                    pst.setString(22, inativo ? "0" : "1");   // ativo
                    pst.setInt(23, ce[0]);
                    pst.setInt(24, ce[0]);
                    pst.setInt(25, ce[1]);
                    pst.setInt(26, ce[1]);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        String chave = semZerosEsquerda(codcli);
                        if (!codcli.isEmpty() && !mapaPorCodigo.containsKey(chave)) {
                            mapaPorCodigo.put(chave, id);
                        }
                        Integer numerico = toIntOrNull(codcli);
                        if (numerico != null && !mapaPorInt.containsKey(numerico)) {
                            mapaPorInt.put(numerico, id);
                        }
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[InterageClienteStep] codcli=" + codcli + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "cliente codcli=" + codcli + " → " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 300 == 0) { try { my.commit(); } catch (SQLException ignore) {} }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo TABCLI: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.put("mapaClienteInterage", mapaPorCodigo);
        ctx.setMapaCliente(mapaPorInt);
        LOG.info("[InterageClienteStep] clientes=" + ins
            + (somenteAtivos ? " inativos que ficaram de FORA=" : " inativos migrados como INATIVOS=") + inativos
            + " telefone recuperado do CONTATO=" + doContato
            + " balcao 'CONSUMIDOR' ignorado=" + balcao
            + " codcli mapeados=" + mapaPorCodigo.size());
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.cliente WHERE id > 2",
                   "rollback InterageClienteStep");
    }
}
