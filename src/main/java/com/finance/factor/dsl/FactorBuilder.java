package com.finance.factor.dsl;

import com.finance.factor.model.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builder for creating factor definitions programmatically
 */
public class FactorBuilder {
    private String name;
    private String description;
    private FactorDefinition.FactorType type;
    private List<DataSource> dataSources = new ArrayList<>();
    private List<String> dependencies = new ArrayList<>();
    private WindowConfig window;
    private SymbolScope symbolScope;
    private String expression;
    private FactorDefinition.OutputType outputType;
    private Map<String, Object> parameters = new HashMap<>();

    public static FactorBuilder factor(String name) {
        FactorBuilder builder = new FactorBuilder();
        builder.name = name;
        return builder;
    }

    public FactorBuilder description(String description) {
        this.description = description;
        return this;
    }

    public FactorBuilder type(FactorDefinition.FactorType type) {
        this.type = type;
        return this;
    }

    public FactorBuilder addDataSource(DataSource.DataType type, String name, String field) {
        this.dataSources.add(DataSource.builder()
            .type(type)
            .name(name)
            .field(field)
            .build());
        return this;
    }

    public FactorBuilder addDependency(String factorName) {
        this.dependencies.add(factorName);
        return this;
    }

    public FactorBuilder tumblingWindow(Duration size) {
        this.window = WindowConfig.builder()
            .type(WindowConfig.WindowType.TUMBLING)
            .size(size)
            .build();
        return this;
    }

    public FactorBuilder slidingWindow(Duration size, Duration slide) {
        this.window = WindowConfig.builder()
            .type(WindowConfig.WindowType.SLIDING)
            .size(size)
            .slide(slide)
            .build();
        return this;
    }

    public FactorBuilder tickWindow(int tickCount) {
        this.window = WindowConfig.builder()
            .type(WindowConfig.WindowType.TICK_COUNT)
            .tickCount(tickCount)
            .build();
        return this;
    }

    public FactorBuilder timeTrigger(Duration interval) {
        if (this.window == null) {
            this.window = WindowConfig.builder().build();
        }
        this.window.setTrigger(TriggerConfig.builder()
            .type(TriggerConfig.TriggerType.TIME_BASED)
            .interval(interval)
            .build());
        return this;
    }

    public FactorBuilder eventTrigger() {
        if (this.window == null) {
            this.window = WindowConfig.builder().build();
        }
        this.window.setTrigger(TriggerConfig.builder()
            .type(TriggerConfig.TriggerType.EVENT_BASED)
            .build());
        return this;
    }

    public FactorBuilder singleSymbol() {
        this.symbolScope = SymbolScope.builder()
            .type(SymbolScope.ScopeType.SINGLE)
            .build();
        return this;
    }

    public FactorBuilder multipleSymbols(List<String> symbols) {
        this.symbolScope = SymbolScope.builder()
            .type(SymbolScope.ScopeType.MULTIPLE)
            .symbols(symbols)
            .build();
        return this;
    }

    public FactorBuilder crossSectional(String symbolGroup) {
        this.symbolScope = SymbolScope.builder()
            .type(SymbolScope.ScopeType.CROSS_SECTIONAL)
            .symbolGroup(symbolGroup)
            .build();
        return this;
    }

    public FactorBuilder expression(String expression) {
        this.expression = expression;
        return this;
    }

    public FactorBuilder outputType(FactorDefinition.OutputType outputType) {
        this.outputType = outputType;
        return this;
    }

    public FactorBuilder parameter(String key, Object value) {
        this.parameters.put(key, value);
        return this;
    }

    public FactorDefinition build() {
        return FactorDefinition.builder()
            .name(name)
            .description(description)
            .type(type)
            .dataSources(dataSources)
            .dependencies(dependencies)
            .window(window)
            .symbolScope(symbolScope)
            .expression(expression)
            .outputType(outputType)
            .parameters(parameters)
            .build();
    }
}
