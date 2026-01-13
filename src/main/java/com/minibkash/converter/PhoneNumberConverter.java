package com.minibkash.converter;

import com.minibkash.util.EncryptionUtil;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = false)
public class PhoneNumberConverter implements AttributeConverter<String, String> {

    private static EncryptionUtil encryptionUtil;

    public static void setEncryptionUtil(EncryptionUtil util) {
        encryptionUtil = util;
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (encryptionUtil == null) {
            throw new IllegalStateException("EncryptionUtil not initialized");
        }
        return encryptionUtil.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (encryptionUtil == null) {
            throw new IllegalStateException("EncryptionUtil not initialized");
        }
        return encryptionUtil.decrypt(dbData);
    }
}
