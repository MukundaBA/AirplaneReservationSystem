package com.airline.exception;

import java.util.List;

public class DeletionConflictException extends RuntimeException {
    private final List<DeletionDependency> dependencies;

    public DeletionConflictException(String message, List<DeletionDependency> dependencies) {
        super(message);
        this.dependencies = List.copyOf(dependencies);
    }

    public List<DeletionDependency> getDependencies() {
        return dependencies;
    }

    public record DeletionDependency(String entityType, long count) {}
}
