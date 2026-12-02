package com.questdsa.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class ProgressStatusConverter implements AttributeConverter<ProgressStatus, String> {

    @Override
    public String convertToDatabaseColumn(ProgressStatus attribute) {
        if (attribute == null) {
            return ProgressStatus.NOT_STARTED.getDbValue();
        }
        return attribute.getDbValue();
    }

    @Override
    public ProgressStatus convertToEntityAttribute(String dbData) {
        return ProgressStatus.fromDbValue(dbData);
    }
}
