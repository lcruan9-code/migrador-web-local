package br.com.lcsistemas.syspdv.excel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lê o arquivo JSON de registros normalizados que o portal envia como "arquivo".
 *
 * <p>O portal (SheetJS, no navegador) lê a planilha .xlsx/.xls/.csv, aplica o
 * mapeamento coluna→campo do LC e serializa cada linha como um objeto já chaveado
 * pelos campos do LC (nome, referencia, codigo_barras, descricao, ncm, cest, cst,
 * preco_custo, preco_venda, estoque, unidade, categoria, fabricante).
 *
 * <p>Formato aceito (qualquer um):
 * <pre>
 *   { "registros": [ { "nome": "...", "preco_venda": "12,50", ... }, ... ] }
 *   [ { "nome": "...", ... }, ... ]
 * </pre>
 *
 * <p>Todos os valores são coeridos para String (números JSON viram texto e são
 * normalizados depois por {@link ExcelValores#parseNumero}).
 */
public final class LeitorPlanilha {

    private static final ObjectMapper JSON = new ObjectMapper();

    private LeitorPlanilha() {}

    /**
     * Resultado da leitura: linhas de PRODUTO e/ou CLIENTE (qualquer um pode vir vazio).
     * O portal pode configurar e enviar os dois numa mesma geração.
     */
    public static final class Planilha {
        public final List<Map<String, String>> produtos;
        public final List<Map<String, String>> clientes;
        public final List<Map<String, String>> fornecedores;
        public final List<Map<String, String>> receber;
        public final List<Map<String, String>> pagar;
        public Planilha(List<Map<String, String>> produtos, List<Map<String, String>> clientes,
                        List<Map<String, String>> fornecedores,
                        List<Map<String, String>> receber, List<Map<String, String>> pagar) {
            this.produtos = produtos; this.clientes = clientes; this.fornecedores = fornecedores;
            this.receber = receber;   this.pagar = pagar;
        }
    }

    /**
     * Formatos aceitos:
     * <pre>
     *   { "produtos": [...], "clientes": [...], "fornecedores": [...],
     *     "receber": [...], "pagar": [...] }                (atual — todos opcionais)
     *   { "entidade": "cliente", "registros": [ {...} ] }  (legado — 1 entidade)
     *   [ {...}, {...} ]                                    (legado — array = produtos)
     * </pre>
     */
    public static Planilha ler(String jsonPath) throws Exception {
        byte[] bytes = Files.readAllBytes(Paths.get(jsonPath));
        JsonNode root = JSON.readTree(bytes);
        if (root == null) throw new Exception("JSON de planilha vazio/ inválido.");

        List<Map<String, String>> produtos = new ArrayList<>();
        List<Map<String, String>> clientes = new ArrayList<>();
        List<Map<String, String>> fornecedores = new ArrayList<>();
        List<Map<String, String>> receber  = new ArrayList<>();
        List<Map<String, String>> pagar    = new ArrayList<>();

        if (root.isArray()) {
            lerArray(root, produtos);                                  // legado: array = produtos
        } else {
            if (root.has("produtos")) lerArray(root.get("produtos"), produtos);
            if (root.has("clientes")) lerArray(root.get("clientes"), clientes);
            if (root.has("fornecedores")) lerArray(root.get("fornecedores"), fornecedores);
            if (root.has("receber"))  lerArray(root.get("receber"),  receber);
            if (root.has("pagar"))    lerArray(root.get("pagar"),    pagar);
            if (root.has("registros")) {                              // legado: {entidade, registros}
                String ent = root.has("entidade") && !root.get("entidade").isNull()
                    ? root.get("entidade").asText().trim().toLowerCase() : "produto";
                lerArray(root.get("registros"),
                    "cliente".equals(ent) ? clientes
                        : "fornecedor".equals(ent) ? fornecedores
                        : "receber".equals(ent) ? receber
                        : "pagar".equals(ent) ? pagar : produtos);
            }
        }
        if (produtos.isEmpty() && clientes.isEmpty() && fornecedores.isEmpty()
            && receber.isEmpty() && pagar.isEmpty())
            throw new Exception("JSON de planilha sem registros de produtos, clientes, "
                + "fornecedores, receber nem pagar.");
        return new Planilha(produtos, clientes, fornecedores, receber, pagar);
    }

    private static void lerArray(JsonNode arr, List<Map<String, String>> out) {
        if (arr == null || !arr.isArray()) return;
        for (JsonNode linha : arr) {
            if (linha == null || !linha.isObject()) continue;
            Map<String, String> reg = new LinkedHashMap<>();
            Iterator<Map.Entry<String, JsonNode>> it = linha.fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();
                JsonNode v = e.getValue();
                reg.put(e.getKey().trim(), (v == null || v.isNull()) ? "" : v.asText());
            }
            out.add(reg);
        }
    }
}
