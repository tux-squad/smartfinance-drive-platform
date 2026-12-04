package com.smartfinance.smartfinancedriveplatform.analytics.domain.services;

import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentCode;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ExperimentVariant;
import com.smartfinance.smartfinancedriveplatform.analytics.domain.model.valueobjects.ParticipantId;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Deterministic SHA-256 hash-based 50/50 split strategy for assigning experiment variants.
 */
@Component
public class DeterministicHashAssignmentStrategy implements VariantAssignmentStrategy {

    @Override
    public ExperimentVariant assignVariant(ParticipantId participantId, ExperimentCode experimentCode) {
        String key = participantId.value() + ":" + experimentCode.value();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(key.getBytes(StandardCharsets.UTF_8));
            int bucket = ((hash[0] & 0xFF) << 8 | (hash[1] & 0xFF)) % 100;
            return bucket < 50 ? ExperimentVariant.CONTROL : ExperimentVariant.VARIANT_A;
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
