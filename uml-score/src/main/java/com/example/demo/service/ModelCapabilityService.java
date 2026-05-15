package com.example.demo.service;

import com.example.demo.entity.ModelCapability;
import com.example.demo.repository.ModelCapabilityRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ModelCapabilityService {

    private final ModelCapabilityRepository repository;

    // EMA smoothing factor
    private static final double ALPHA = 0.2;
    // Penalty for requiring supplementary instructions
    private static final double RESCORE_PENALTY = 5.0;

    public ModelCapabilityService(ModelCapabilityRepository repository) {
        this.repository = repository;
    }

    public List<ModelCapability> getAllCapabilities() {
        return repository.findAll();
    }

    /**
     * Calculates the single-task accuracy and updates the model's global capability score.
     * 
     * @param modelName Model name (e.g., "OpenAI")
     * @param ignoredDeductionsPoints Sum of points for deductions that user marked as unreasonable
     * @param hasSupplementary Whether the user provided supplementary instructions indicating missed points
     * @return The calculated single-task accuracy (Acc_i)
     */
    public double evaluateAndUpdateCapability(String modelName, int ignoredDeductionsPoints, boolean hasSupplementary) {
        if (modelName == null || modelName.isEmpty()) {
            return 100.0;
        }

        // 1. Calculate single-task accuracy (Acc_i)
        // Base is 100. Subtract points of false positives (ignored deductions).
        double accI = 100.0 - ignoredDeductionsPoints;
        
        // Subtract penalty for false negatives (missing things found via supplementary instruction)
        if (hasSupplementary) {
            accI -= RESCORE_PENALTY;
        }

        // Clamp between 0 and 100
        accI = Math.max(0.0, Math.min(100.0, accI));

        // 2. Fetch current capability or initialize
        ModelCapability mc = repository.findByModelName(modelName);
        if (mc == null) {
            mc = new ModelCapability();
            mc.setModelName(modelName);
            mc.setCapabilityScore(100.0); // Initial baseline
            mc.setTotalEvaluations(0);
            repository.insert(mc);
        }

        // 3. Update using Exponential Moving Average (EMA)
        double oldScore = mc.getCapabilityScore();
        double newScore = (ALPHA * accI) + ((1.0 - ALPHA) * oldScore);
        
        // Update entity
        mc.setCapabilityScore(newScore);
        mc.setTotalEvaluations(mc.getTotalEvaluations() + 1);

        repository.update(mc);

        return accI;
    }
}
