package com.questdsa.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RevisionStatusConverter implements AttributeConverter<RevisionStatus, String> {

    @Override
    public String convertToDatabaseColumn(RevisionStatus attribute) {
        if (attribute == null) {
            return RevisionStatus.TO_REVISE.getDbValue();
        }
        return attribute.getDbValue();
    }

    @Override
    public RevisionStatus convertToEntityAttribute(String dbData) {
        return RevisionStatus.fromDbValue(dbData);
    }
}
