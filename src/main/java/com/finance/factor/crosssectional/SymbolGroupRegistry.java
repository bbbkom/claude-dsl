package com.finance.factor.crosssectional;

import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry for managing symbol groups
 */
@Slf4j
public class SymbolGroupRegistry {

    private final Map<String, SymbolGroup> groups = new ConcurrentHashMap<>();

    /**
     * Register a symbol group
     */
    public void registerGroup(SymbolGroup group) {
        groups.put(group.getName(), group);
        log.info("Registered symbol group: {} with {} symbols",
                 group.getName(), group.size());
    }

    /**
     * Get a symbol group by name
     */
    public SymbolGroup getGroup(String name) {
        return groups.get(name);
    }

    /**
     * Get all symbols in a group
     */
    public Set<String> getSymbols(String groupName) {
        SymbolGroup group = groups.get(groupName);
        return group == null ? Collections.emptySet() : group.getSymbols();
    }

    /**
     * Check if a group exists
     */
    public boolean hasGroup(String name) {
        return groups.containsKey(name);
    }

    /**
     * Get all registered group names
     */
    public Set<String> getGroupNames() {
        return Collections.unmodifiableSet(groups.keySet());
    }

    /**
     * Remove a group
     */
    public void removeGroup(String name) {
        groups.remove(name);
        log.info("Removed symbol group: {}", name);
    }

    /**
     * Create a dynamic group from a list of symbols
     */
    public SymbolGroup createDynamicGroup(String name, Set<String> symbols) {
        SymbolGroup group = SymbolGroup.builder()
                .name(name)
                .description("Dynamic group: " + name)
                .symbols(symbols)
                .build();
        registerGroup(group);
        return group;
    }
}
