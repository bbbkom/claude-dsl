package com.finance.factor.dependency;

/**
 * Exception thrown when cyclic dependency is detected
 */
public class CyclicDependencyException extends Exception {
    public CyclicDependencyException(String message) {
        super(message);
    }

    public CyclicDependencyException(String message, Throwable cause) {
        super(message, cause);
    }
}
