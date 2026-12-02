package com.questdsa.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class XpTransactionTypeConverter implements AttributeConverter<XpTransactionType, String> {

    @Override
    public String convertToDatabaseColumn(XpTransactionType attribute) {
        if (attribute == null) {
            return null;
        }
        return attribute.getValue();
    }

    @Override
    public XpTransactionType convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) {
            return null;
        }
        return XpTransactionType.fromValue(dbData);
    }
}
