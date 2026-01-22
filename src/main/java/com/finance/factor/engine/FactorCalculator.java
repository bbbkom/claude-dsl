package com.finance.factor.engine;

import com.finance.factor.model.FactorDefinition;

/**
 * Interface for factor calculation
 */
public interface FactorCalculator {
    /**
     * Calculate factor value
     */
    Object calculate(FactorDefinition definition, FactorContext context);

    /**
     * Get calculator name
     */
    String getName();

    /**
     * Check if this calculator supports the given factor type
     */
    boolean supports(FactorDefinition.FactorType type);
}
