package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.QueryDsl;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import org.springframework.stereotype.Component;

@Component
public class SchemaValidator {

    private final MetadataProvider metadataProvider;

    public SchemaValidator(MetadataProvider metadataProvider) {
        this.metadataProvider = metadataProvider;
    }

    public ValidationResult validate(QueryDsl dsl) {
        ValidationResult result = new ValidationResult();

        // Layer 1: 结构校验
        result = StructuralValidator.validate(dsl);
        if (!result.isSuccess()) return result;

        // Layer 2: 语义校验
        result = SemanticValidator.validate(dsl, metadataProvider);
        if (!result.isSuccess()) return result;

        // Layer 3: 关系校验 (需要 CalciteSchema，在 Task 6 后增强)
        result = RelationalValidator.validate(dsl, metadataProvider);
        if (!result.isSuccess()) return result;

        // Layer 4: 安全校验
        result = SecurityValidator.validate(dsl, metadataProvider);

        return result;
    }
}
