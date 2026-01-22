package com.finance.factor.dependency;

import com.finance.factor.model.FactorDefinition;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

/**
 * Dependency graph for factor computation order
 */
@Slf4j
public class DependencyGraph {
    private final Map<String, FactorDefinition> factors;
    private final Map<String, Set<String>> adjacencyList;
    private final Map<String, Integer> inDegree;

    public DependencyGraph() {
        this.factors = new HashMap<>();
        this.adjacencyList = new HashMap<>();
        this.inDegree = new HashMap<>();
    }

    /**
     * Add a factor to the dependency graph
     */
    public void addFactor(FactorDefinition factor) {
        String name = factor.getName();
        factors.put(name, factor);
        adjacencyList.putIfAbsent(name, new HashSet<>());
        inDegree.putIfAbsent(name, 0);

        // Build edges based on dependencies
        if (factor.getDependencies() != null) {
            for (String dependency : factor.getDependencies()) {
                adjacencyList.putIfAbsent(dependency, new HashSet<>());
                adjacencyList.get(dependency).add(name);
                inDegree.put(name, inDegree.getOrDefault(name, 0) + 1);
                inDegree.putIfAbsent(dependency, 0);
            }
        }
    }

    /**
     * Topological sort to determine computation order
     */
    public List<String> getComputationOrder() throws CyclicDependencyException {
        List<String> result = new ArrayList<>();
        Map<String, Integer> tempInDegree = new HashMap<>(inDegree);
        Queue<String> queue = new LinkedList<>();

        // Find all factors with no dependencies
        for (Map.Entry<String, Integer> entry : tempInDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.offer(entry.getKey());
            }
        }

        while (!queue.isEmpty()) {
            String current = queue.poll();
            result.add(current);

            // Reduce in-degree for dependent factors
            if (adjacencyList.containsKey(current)) {
                for (String dependent : adjacencyList.get(current)) {
                    int newInDegree = tempInDegree.get(dependent) - 1;
                    tempInDegree.put(dependent, newInDegree);
                    if (newInDegree == 0) {
                        queue.offer(dependent);
                    }
                }
            }
        }

        // Check for cyclic dependencies
        if (result.size() != factors.size()) {
            throw new CyclicDependencyException("Cyclic dependency detected in factors");
        }

        log.info("Factor computation order: {}", result);
        return result;
    }

    /**
     * Get direct dependencies of a factor
     */
    public Set<String> getDependencies(String factorName) {
        FactorDefinition factor = factors.get(factorName);
        if (factor == null || factor.getDependencies() == null) {
            return Collections.emptySet();
        }
        return new HashSet<>(factor.getDependencies());
    }

    /**
     * Get all factors that depend on this factor
     */
    public Set<String> getDependents(String factorName) {
        return adjacencyList.getOrDefault(factorName, Collections.emptySet());
    }

    /**
     * Get factor definition by name
     */
    public FactorDefinition getFactor(String name) {
        return factors.get(name);
    }

    /**
     * Get all factors
     */
    public Collection<FactorDefinition> getAllFactors() {
        return factors.values();
    }

    /**
     * Detect circular dependencies
     */
    public boolean hasCycle() {
        try {
            getComputationOrder();
            return false;
        } catch (CyclicDependencyException e) {
            return true;
        }
    }
}
