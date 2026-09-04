package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.LocalEstoqueEncontrado;
import br.com.lcsistemas.syspdv.unificador.modelo.ParDedup;
import br.com.lcsistemas.syspdv.unificador.modelo.PreviaDedup;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.util.List;

/**
 * Etapa 1 do unificador: descreve os dumps e propõe a alocação.
 *
 * A serialização fica separada do transporte para poder ser testada sem HTTP e sem
 * Docker — é o contrato que a tela consome.
 */
public final class UnificadorInspecao {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** Quantos pares "casaria só por nome" mostrar ao operador. */
    public static final int LIMITE_AMOSTRA = 20;

    private UnificadorInspecao() {}

    public static String montarJson(String jobId, DumpInspecionado matriz,
                                    List<DumpInspecionado> filiais,
                                    List<PreviaDedup> previas,
                                    List<AlocacaoProposta> alocacao) throws IOException {
        ObjectNode raiz = JSON.createObjectNode();
        raiz.put("jobId", jobId);
        raiz.put("status", "aguardando_confirmacao");
        raiz.set("matriz", dumpParaJson(matriz));

        ArrayNode arrFiliais = raiz.putArray("filiais");
        for (int i = 0; i < filiais.size(); i++) {
            ObjectNode n = dumpParaJson(filiais.get(i));
            n.set("previaDedup", previaParaJson(previas.get(i)));
            arrFiliais.add(n);
        }

        ArrayNode arrAloc = raiz.putArray("alocacao");
        for (AlocacaoProposta a : alocacao) {
            ObjectNode n = arrAloc.addObject();
            n.put("schemaFilial", a.getSchemaFilial());
            n.put("idEmpresa",    a.getIdEmpresa());
            if (a.getIdLocalEstoque() == null) n.putNull("idLocalEstoque");
            else n.put("idLocalEstoque", a.getIdLocalEstoque().intValue());
            n.put("criarEmpresa", a.isCriarEmpresa());
            n.put("criarLocal",   a.isCriarLocal());
            n.put("motivo",       a.getMotivo());
        }
        return JSON.writerWithDefaultPrettyPrinter().writeValueAsString(raiz);
    }

    private static ObjectNode dumpParaJson(DumpInspecionado d) {
        ObjectNode n = JSON.createObjectNode();
        n.put("papel",   d.getPapel());
        n.put("schema",  d.getSchema());
        n.put("arquivo", d.getArquivo());

        ArrayNode emp = n.putArray("empresas");
        for (EmpresaEncontrada e : d.getEmpresas()) {
            ObjectNode x = emp.addObject();
            x.put("id",             e.getId());
            x.put("razaoSocial",    e.getRazaoSocial());
            x.put("cnpj",           e.getCnpj());
            x.put("estado",         e.getEstado().name());
            x.put("produtos",       e.getProdutos());
            x.put("saldos",         e.getSaldos());
            x.put("receber",        e.getReceber());
            x.put("pagar",          e.getPagar());
            x.put("vendas",         e.getVendas());
            x.put("totalMovimento", e.getTotalMovimento());
        }

        ArrayNode loc = n.putArray("locaisEstoque");
        for (LocalEstoqueEncontrado l : d.getLocais()) {
            ObjectNode x = loc.addObject();
            x.put("id",        l.getId());
            x.put("idEmpresa", l.getIdEmpresa());
            x.put("nome",      l.getNome());
            x.put("ativo",     l.isAtivo());
        }
        return n;
    }

    private static ObjectNode previaParaJson(PreviaDedup p) {
        ObjectNode n = JSON.createObjectNode();
        n.put("produtoPorBarras",       p.getProdutoPorBarras());
        n.put("produtoSoPorNome",       p.getProdutoSoPorNome());
        n.put("produtoNovo",            p.getProdutoNovo());
        n.put("clientePorDocumento",    p.getClientePorDocumento());
        n.put("clienteNovo",            p.getClienteNovo());
        n.put("fornecedorPorDocumento", p.getFornecedorPorDocumento());
        n.put("fornecedorNovo",         p.getFornecedorNovo());

        ArrayNode arr = n.putArray("amostraNome");
        for (ParDedup par : p.getAmostraNome()) {
            ObjectNode x = arr.addObject();
            x.put("idOrigem",   par.getIdOrigem());
            x.put("nomeOrigem", par.getNomeOrigem());
            x.put("idDestino",  par.getIdDestino());
        }
        return n;
    }
}
