package br.com.lcsistemas.syspdv.digisat;

import org.bson.BsonBinaryReader;
import org.bson.BsonDocument;
import org.bson.BsonValue;
import org.bson.ByteBufNIO;
import org.bson.codecs.BsonDocumentCodec;
import org.bson.codecs.DecoderContext;
import org.bson.io.ByteBufferBsonInput;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Importa um dump MongoDB do DIGISAT (arquivos {@code <Colecao>.bson.gz}) para um MySQL,
 * reproduzindo EXATAMENTE a estrutura normalizada esperada pelos steps Digisat*
 * (mesmas regras do ETL Python: snake_case + prefixo p/ embutidos, arrays viram
 * tabelas-filhas {@code pai__campo} com {@code cid/parent_id/idx}, {@code _t}→{@code tipo},
 * {@code _id}→{@code id}).
 *
 * <p>Só carrega as coleções necessárias à migração (whitelist abaixo) — não o dump inteiro.
 */
public final class DigisatDumpImporter {

    /** Coleções (arquivos .bson) que os steps Digisat realmente leem. */
    public static final String[] COLECOES = {
        "ProdutosServicos", "ProdutosServicosEmpresa", "Precos", "Estoques",
        "RelacoesProdutoFornecedor", "Pessoas", "OperacoesFiscais",
        "TributacoesEstadual", "TributacoesFederal", "TributacoesPISCOFINS", "TributacoesIPI"
    };

    private static final int BATCH = 200;

    private final Path dumpDir;
    private final Connection conn;     // conexão MySQL de destino (schema já selecionado)
    private final java.util.function.Consumer<String> log;

    public DigisatDumpImporter(Path dumpDir, Connection conn, java.util.function.Consumer<String> log) {
        this.dumpDir = dumpDir;
        this.conn = conn;
        this.log = log != null ? log : s -> {};
    }

    // ───────────────────────── naming (espelho do Python) ─────────────────────────
    static String snake(String s) {
        String r = s.replaceAll("(.)([A-Z][a-z]+)", "$1_$2");
        r = r.replaceAll("([a-z0-9])([A-Z])", "$1_$2");
        return r.toLowerCase();
    }
    static String sanitize(String name) {
        String r = snake(name).replaceAll("[^0-9a-z]+", "_").replaceAll("_+", "_");
        r = r.replaceAll("^_+", "").replaceAll("_+$", "");
        if (r.isEmpty()) r = "col";
        if (Character.isDigit(r.charAt(0))) r = "c_" + r;
        return r;
    }
    static String cap64(String name) {
        if (name.length() <= 64) return name;
        String h = md5hex(name).substring(0, 6);
        return name.substring(0, 57) + "_" + h;
    }
    private static String md5hex(String s) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return Integer.toHexString(s.hashCode()); }
    }

    // ───────────────────────── modelo de coluna/tabela ─────────────────────────
    /** Tipo agregado de uma coluna durante a descoberta. */
    private static final class Col {
        boolean seenStr, seenInt, seenDouble, seenDec, seenBool, seenDate, seenOid, seenBin;
        int maxLen = 1;
        String sqlType() {
            boolean numeric = (seenInt || seenDouble || seenDec) && !seenStr && !seenOid && !seenDate && !seenBin;
            if (seenBool && !seenStr && !seenOid && !seenDate && !seenBin && !seenInt && !seenDouble && !seenDec)
                return "TINYINT(1)";
            if (numeric) {
                if (seenDouble || seenDec) return "DOUBLE";
                return "BIGINT";
            }
            if (seenDate && !seenStr && !seenOid && !seenInt && !seenDouble && !seenDec && !seenBin) return "DATETIME";
            if ((seenOid) && !seenStr && !seenInt && !seenDouble && !seenDec && !seenDate && !seenBin) return "VARCHAR(32)";
            if (maxLen <= 255) return "VARCHAR(255)";
            return "LONGTEXT";
        }
    }
    /** Tabela descoberta (principal ou filha). */
    private static final class Tab {
        final String name;
        final boolean child;
        final String parentName;          // null se principal
        final boolean parentIsMain;       // tipo de parent_id (VARCHAR(32) vs BIGINT)
        final LinkedHashMap<String, String> colPath = new LinkedHashMap<>(); // rawpath -> finalcol
        final LinkedHashMap<String, Col> cols = new LinkedHashMap<>();        // finalcol -> Col
        long cidSeq = 0;
        Tab(String name, boolean child, String parentName, boolean parentIsMain) {
            this.name = name; this.child = child; this.parentName = parentName; this.parentIsMain = parentIsMain;
        }
        String registerCol(String rawPrefix, String key) {
            String full = rawPrefix.isEmpty() ? key : rawPrefix + "/" + key;
            String f = colPath.get(full);
            if (f != null) return f;
            String base = cap64(sanitize(full.replace('/', '_')));
            String fin = base; int i = 2;
            while (cols.containsKey(fin)) { fin = cap64((base.length() > 60 ? base.substring(0, 60) : base) + "_" + i); i++; }
            colPath.put(full, fin);
            cols.put(fin, new Col());
            return fin;
        }
    }

    private final LinkedHashMap<String, Tab> tables = new LinkedHashMap<>();
    private final Map<String, List<Map<String, Object>>> rows = new LinkedHashMap<>();

    private Tab getTab(String name, boolean child, String parent, boolean parentIsMain) {
        Tab t = tables.get(name);
        if (t == null) { t = new Tab(name, child, parent, parentIsMain); tables.put(name, t); rows.put(name, new ArrayList<>()); }
        return t;
    }
    private static String childName(String parent, String pathCol) { return cap64(sanitize(parent + "__" + pathCol)); }

    // ───────────────────────── leitura BSON ─────────────────────────
    private static byte[] gunzip(Path p) throws Exception {
        try (InputStream in = new GZIPInputStream(new FileInputStream(p.toFile()))) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        }
    }
    private static List<BsonDocument> readDocs(byte[] all) {
        List<BsonDocument> out = new ArrayList<>();
        if (all.length == 0) return out;
        ByteBufferBsonInput input = new ByteBufferBsonInput(new ByteBufNIO(ByteBuffer.wrap(all)));
        BsonDocumentCodec codec = new BsonDocumentCodec();
        try {
            while (input.hasRemaining()) {
                BsonBinaryReader reader = new BsonBinaryReader(input);
                out.add(codec.decode(reader, DecoderContext.builder().build()));
            }
        } finally { input.close(); }
        return out;
    }

    // ───────────────────────── flatten (descoberta + carga) ─────────────────────────
    private void walk(Tab t, BsonDocument obj, String rawPrefix, Map<String, Object> row, String rid, boolean main) {
        for (Map.Entry<String, BsonValue> e : obj.entrySet()) {
            String k = e.getKey();
            BsonValue v = e.getValue();
            if (k.equals("_id") && rawPrefix.isEmpty() && main) continue; // PK 'id'
            if (k.equals("_t")) {
                String col = t.registerCol(rawPrefix, "tipo");
                String tv = null;
                if (v.isArray() && !v.asArray().isEmpty()) {
                    BsonValue last = v.asArray().get(v.asArray().size() - 1);
                    tv = last.isString() ? last.asString().getValue() : last.toString();
                } else if (v.isString()) tv = v.asString().getValue();
                t.cols.get(col).seenStr = true; if (tv != null) t.cols.get(col).maxLen = Math.max(t.cols.get(col).maxLen, tv.length());
                if (row != null) row.put(col, tv);
                continue;
            }
            String keyName = k.equals("_id") ? "id" : k;
            String full = rawPrefix.isEmpty() ? keyName : rawPrefix + "/" + keyName;

            if (v.isNull()) {
                String col = t.registerCol(rawPrefix, keyName);
                if (row != null) row.put(col, null);
            } else if (v.isDocument()) {
                walk(t, v.asDocument(), full, row, rid, main);
            } else if (v.isArray()) {
                String pathCol = cap64(sanitize(full.replace('/', '_')));
                String cname = childName(t.name, pathCol);
                Tab child = getTab(cname, true, t.name, main);
                int idx = 0;
                for (BsonValue el : v.asArray()) {
                    String ccid = String.valueOf(++child.cidSeq);
                    Map<String, Object> crow = row != null ? new LinkedHashMap<>() : null;
                    if (crow != null) { crow.put("cid", Long.valueOf(ccid)); crow.put("parent_id", rid); crow.put("idx", idx); }
                    if (el.isDocument()) {
                        walk(child, el.asDocument(), "", crow, ccid, false);
                    } else if (el.isArray()) {
                        BsonDocument wrap = new BsonDocument("valor", el);
                        walk(child, wrap, "", crow, ccid, false);
                    } else {
                        String col = child.registerCol("", "valor");
                        observe(child.cols.get(col), el);
                        if (crow != null) crow.put(col, scalar(el));
                    }
                    if (crow != null) rows.get(cname).add(crow);
                    idx++;
                }
            } else {
                String col = t.registerCol(rawPrefix, keyName);
                observe(t.cols.get(col), v);
                if (row != null) row.put(col, scalar(v));
            }
        }
    }

    private static void observe(Col c, BsonValue v) {
        switch (v.getBsonType()) {
            case STRING:  c.seenStr = true; c.maxLen = Math.max(c.maxLen, v.asString().getValue().length()); break;
            case INT32:   c.seenInt = true; break;
            case INT64:   c.seenInt = true; break;
            case DOUBLE:  c.seenDouble = true; break;
            case DECIMAL128: c.seenDec = true; break;
            case BOOLEAN: c.seenBool = true; break;
            case DATE_TIME: c.seenDate = true; break;
            case OBJECT_ID: c.seenOid = true; break;
            case BINARY:  c.seenBin = true; c.maxLen = 255; break;
            default:      c.seenStr = true; c.maxLen = Math.max(c.maxLen, 64);
        }
    }
    /** Converte um BsonValue escalar para o objeto JDBC apropriado. */
    private static Object scalar(BsonValue v) {
        switch (v.getBsonType()) {
            case STRING:  return v.asString().getValue();
            case INT32:   return v.asInt32().getValue();
            case INT64:   return v.asInt64().getValue();
            case DOUBLE:  return v.asDouble().getValue();
            case DECIMAL128: return v.asDecimal128().getValue().bigDecimalValue();
            case BOOLEAN: return v.asBoolean().getValue() ? 1 : 0;
            case DATE_TIME: return new java.sql.Timestamp(v.asDateTime().getValue());
            case OBJECT_ID: return v.asObjectId().getValue().toHexString();
            case BINARY:  return null; // imagens etc. — não usadas pelos steps
            default:      return v.toString();
        }
    }

    // ───────────────────────── execução ─────────────────────────
    public void importar() throws Exception {
        // PASS 1 — descoberta + coleta de linhas
        for (String coll : COLECOES) {
            Path f = dumpDir.resolve(coll + ".bson.gz");
            if (!Files.exists(f)) { log.accept("[importer] aviso: ausente " + f.getFileName()); continue; }
            String tname = cap64(sanitize(coll));
            Tab t = getTab(tname, false, null, true);
            byte[] all = gunzip(f);
            List<BsonDocument> docs = readDocs(all);
            for (BsonDocument d : docs) {
                String rid = d.containsKey("_id") && d.get("_id").isObjectId()
                        ? d.get("_id").asObjectId().getValue().toHexString()
                        : (d.containsKey("_id") ? d.get("_id").toString() : null);
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", rid);
                walk(t, d, "", row, rid, true);
                rows.get(tname).add(row);
            }
            log.accept("[importer] " + coll + " → " + tname + " (" + docs.size() + " docs)");
        }

        // PASS 2 — DDL + INSERT
        Statement st = conn.createStatement();
        for (Tab t : tables.values()) {
            StringBuilder ddl = new StringBuilder("CREATE TABLE `" + t.name + "` (\n");
            List<String> defs = new ArrayList<>();
            if (!t.child) defs.add("`id` VARCHAR(32)");
            else { defs.add("`cid` BIGINT NOT NULL"); defs.add("`parent_id` " + (t.parentIsMain ? "VARCHAR(32)" : "BIGINT")); defs.add("`idx` INT"); }
            for (Map.Entry<String, Col> c : t.cols.entrySet()) defs.add("`" + c.getKey() + "` " + c.getValue().sqlType() + " NULL");
            if (!t.child) defs.add("PRIMARY KEY (`id`)"); else { defs.add("PRIMARY KEY (`cid`)"); defs.add("KEY `k_parent` (`parent_id`)"); }
            ddl.append("  ").append(String.join(",\n  ", defs)).append("\n) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            st.execute("DROP TABLE IF EXISTS `" + t.name + "`");
            st.execute(ddl.toString());
        }
        st.close();
        conn.commit();

        for (Tab t : tables.values()) {
            List<Map<String, Object>> data = rows.get(t.name);
            if (data == null || data.isEmpty()) continue;
            List<String> meta = t.child ? java.util.Arrays.asList("cid", "parent_id", "idx") : java.util.Arrays.asList("id");
            List<String> dataCols = new ArrayList<>(t.cols.keySet());
            List<String> allCols = new ArrayList<>(meta); allCols.addAll(dataCols);
            StringBuilder sql = new StringBuilder("INSERT INTO `" + t.name + "` (");
            for (int i = 0; i < allCols.size(); i++) { if (i > 0) sql.append(","); sql.append("`").append(allCols.get(i)).append("`"); }
            sql.append(") VALUES (");
            for (int i = 0; i < allCols.size(); i++) sql.append(i > 0 ? ",?" : "?");
            sql.append(")");
            PreparedStatement pst = conn.prepareStatement(sql.toString());
            int n = 0;
            for (Map<String, Object> r : data) {
                int idx = 1;
                for (String c : allCols) pst.setObject(idx++, r.get(c));
                pst.addBatch();
                if (++n % BATCH == 0) pst.executeBatch();
            }
            pst.executeBatch();
            pst.close();
            conn.commit();
            log.accept("[importer] inseridos " + data.size() + " em " + t.name);
        }
    }
}
