package com.finance.factor.dsl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.finance.factor.model.FactorDefinition;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * DSL parser for factor definitions
 */
@Slf4j
public class FactorDSLParser {
    private final ObjectMapper yamlMapper;

    public FactorDSLParser() {
        this.yamlMapper = new ObjectMapper(new YAMLFactory());
        this.yamlMapper.findAndRegisterModules();
    }

    /**
     * Parse factor definition from YAML file
     */
    public FactorDefinition parseFromFile(String filePath) throws IOException {
        File file = new File(filePath);
        log.info("Parsing factor definition from file: {}", filePath);
        return yamlMapper.readValue(file, FactorDefinition.class);
    }

    /**
     * Parse factor definition from YAML string
     */
    public FactorDefinition parseFromString(String yamlContent) throws IOException {
        log.info("Parsing factor definition from string");
        return yamlMapper.readValue(yamlContent, FactorDefinition.class);
    }

    /**
     * Parse factor definition from input stream
     */
    public FactorDefinition parseFromStream(InputStream inputStream) throws IOException {
        log.info("Parsing factor definition from stream");
        return yamlMapper.readValue(inputStream, FactorDefinition.class);
    }

    /**
     * Parse multiple factor definitions from a directory
     */
    public List<FactorDefinition> parseFromDirectory(String directoryPath) throws IOException {
        File directory = new File(directoryPath);
        List<FactorDefinition> factors = new ArrayList<>();

        if (!directory.isDirectory()) {
            throw new IllegalArgumentException("Path is not a directory: " + directoryPath);
        }

        File[] files = directory.listFiles((dir, name) ->
            name.endsWith(".yaml") || name.endsWith(".yml"));

        if (files != null) {
            for (File file : files) {
                try {
                    FactorDefinition factor = parseFromFile(file.getAbsolutePath());
                    factors.add(factor);
                    log.info("Loaded factor: {}", factor.getName());
                } catch (Exception e) {
                    log.error("Failed to parse factor from file: {}", file.getName(), e);
                }
            }
        }

        return factors;
    }

    /**
     * Serialize factor definition to YAML string
     */
    public String toYaml(FactorDefinition factor) throws IOException {
        return yamlMapper.writeValueAsString(factor);
    }
}
