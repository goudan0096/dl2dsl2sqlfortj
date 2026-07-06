package com.example.dl2dsl2sqlfortj.metadata.provider;

import com.example.dl2dsl2sqlfortj.metadata.model.*;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class FileBasedMetadataProvider implements MetadataProvider {

    private static final String METADATA_ROOT = "metadata/";
    private static final String DOMAINS_FILE = METADATA_ROOT + "domains.yml";

    private Map<String, DomainInfo> domains = new LinkedHashMap<>();
    private Map<String, TableDef> tableDefs = new LinkedHashMap<>();
    private Map<String, SemanticModel> models = new LinkedHashMap<>();

    public FileBasedMetadataProvider() {
        loadMetadata();
    }

    @SuppressWarnings("unchecked")
    private void loadMetadata() {
        Yaml yaml = new Yaml();
        // 加载域注册文件
        InputStream domainsStream = getClass().getClassLoader()
                .getResourceAsStream(DOMAINS_FILE);
        if (domainsStream == null) {
            throw new IllegalStateException("Metadata file not found: " + DOMAINS_FILE);
        }
        Map<String, Object> domainsConfig = yaml.load(domainsStream);
        List<Map<String, Object>> domainList = (List<Map<String, Object>>) domainsConfig.get("domains");

        for (Map<String, Object> domainMap : domainList) {
            String domainName = (String) domainMap.get("name");
            String domainDesc = (String) domainMap.get("description");
            domains.put(domainName, new DomainInfo(domainName, domainDesc));

            List<String> tableNames = (List<String>) domainMap.get("tables");
            List<TableDef> tables = new ArrayList<>();
            for (String tableName : tableNames) {
                String modelFile = METADATA_ROOT + domainName + "/" + tableName + ".model.yml";
                InputStream modelStream = getClass().getClassLoader()
                        .getResourceAsStream(modelFile);
                if (modelStream != null) {
                    Map<String, Object> modelMap = yaml.load(modelStream);
                    TableDef tableDef = parseTableDef(modelMap);
                    tables.add(tableDef);
                    tableDefs.put(tableDef.getSemanticName(), tableDef);
                }
            }

            SemanticModel model = new SemanticModel();
            model.setDomainName(domainName);
            model.setTables(tables);
            models.put(domainName, model);
        }
    }

    @SuppressWarnings("unchecked")
    private TableDef parseTableDef(Map<String, Object> map) {
        TableDef def = new TableDef();
        def.setDomain((String) map.get("domain"));
        def.setSemanticName((String) map.get("semanticName"));
        def.setPhysicalTable((String) map.get("physicalTable"));
        def.setDescription((String) map.get("description"));
        def.setBusinessAliases((List<String>) map.get("businessAliases"));

        // 解析列
        List<Map<String, Object>> columnsRaw = (List<Map<String, Object>>) map.get("columns");
        List<ColumnDef> columns = new ArrayList<>();
        for (Map<String, Object> colRaw : columnsRaw) {
            ColumnDef col = new ColumnDef();
            col.setSemanticName((String) colRaw.get("semanticName"));
            col.setPhysicalName((String) colRaw.get("physicalName"));
            col.setType((String) colRaw.get("type"));
            col.setPrimaryKey(Boolean.TRUE.equals(colRaw.get("primaryKey")));
            col.setNullable(!Boolean.FALSE.equals(colRaw.get("nullable")));
            col.setDescription((String) colRaw.get("description"));
            col.setBusinessAliases((List<String>) colRaw.get("businessAliases"));
            col.setEnumValues((List<String>) colRaw.get("enumValues"));

            Map<String, Object> fkRaw = (Map<String, Object>) colRaw.get("foreignKey");
            if (fkRaw != null) {
                ColumnDef.ForeignKeyRef fk = new ColumnDef.ForeignKeyRef();
                fk.setTable((String) fkRaw.get("table"));
                fk.setColumn((String) fkRaw.get("column"));
                col.setForeignKey(fk);
            }
            columns.add(col);
        }
        def.setColumns(columns);

        // 解析关系
        List<Map<String, Object>> relsRaw = (List<Map<String, Object>>) map.get("relationships");
        if (relsRaw != null) {
            List<TableDef.RelationshipDef> rels = new ArrayList<>();
            for (Map<String, Object> relRaw : relsRaw) {
                TableDef.RelationshipDef rel = new TableDef.RelationshipDef();
                rel.setName((String) relRaw.get("name"));
                rel.setType((String) relRaw.get("type"));
                rel.setTargetTable((String) relRaw.get("targetTable"));
                rel.setJoinColumn((String) relRaw.get("joinColumn"));
                rels.add(rel);
            }
            def.setRelationships(rels);
        }

        // 解析安全配置
        Map<String, Object> secRaw = (Map<String, Object>) map.get("security");
        if (secRaw != null) {
            TableDef.SecurityDef sec = new TableDef.SecurityDef();
            sec.setSensitiveColumns((List<String>) secRaw.get("sensitiveColumns"));
            sec.setForbidWrite(Boolean.TRUE.equals(secRaw.get("forbidWrite")));
            def.setSecurity(sec);
        }

        return def;
    }

    @Override
    public List<DomainInfo> listDomains() {
        return new ArrayList<>(domains.values());
    }

    @Override
    public SemanticModel getModel(String domainName) {
        SemanticModel model = models.get(domainName);
        if (model == null) {
            throw new IllegalArgumentException("Domain not found: " + domainName);
        }
        return model;
    }

    @Override
    public List<TableSummary> getAllTableSummaries() {
        return tableDefs.values().stream()
                .map(td -> new TableSummary(
                        td.getSemanticName(),
                        td.getDescription(),
                        td.getBusinessAliases(),
                        td.getColumns().stream()
                                .map(ColumnDef::getSemanticName)
                                .collect(Collectors.toList())))
                .collect(Collectors.toList());
    }

    @Override
    public TableDef getTableDef(String semanticTableName) {
        TableDef def = tableDefs.get(semanticTableName);
        if (def == null) {
            throw new IllegalArgumentException("Table not found: " + semanticTableName);
        }
        return def;
    }

    @Override
    public List<JoinPath> getJoinPaths(String fromTable, String toTable) {
        TableDef fromDef = tableDefs.get(fromTable);
        if (fromDef == null) return Collections.emptyList();

        List<JoinPath> paths = new ArrayList<>();
        // 直接外键
        for (ColumnDef col : fromDef.getColumns()) {
            if (col.getForeignKey() != null && col.getForeignKey().getTable().equals(toTable)) {
                paths.add(new JoinPath(
                        fromTable, toTable,
                        col.getSemanticName(), col.getForeignKey().getColumn(),
                        "MANY_TO_ONE"));
            }
        }
        // 反向关系
        if (fromDef.getRelationships() != null) {
            for (TableDef.RelationshipDef rel : fromDef.getRelationships()) {
                if (rel.getTargetTable().equals(toTable)) {
                    if ("MANY_TO_ONE".equals(rel.getType())) {
                        paths.add(new JoinPath(fromTable, toTable, rel.getJoinColumn(), "id", rel.getType()));
                    } else {
                        // ONE_TO_MANY or ONE_TO_ONE: joinColumn is on target table
                        paths.add(new JoinPath(fromTable, toTable, "id", rel.getJoinColumn(), rel.getType()));
                    }
                }
            }
        }
        return paths;
    }

    @Override
    public void refresh() {
        domains.clear();
        tableDefs.clear();
        models.clear();
        loadMetadata();
    }
}
