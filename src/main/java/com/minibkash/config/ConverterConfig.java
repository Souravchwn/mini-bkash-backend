package com.minibkash.config;

import com.minibkash.converter.PhoneNumberConverter;
import com.minibkash.util.EncryptionUtil;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class ConverterConfig {

    private final EncryptionUtil encryptionUtil;

    @PostConstruct
    public void init() {
        PhoneNumberConverter.setEncryptionUtil(encryptionUtil);
    }
}
