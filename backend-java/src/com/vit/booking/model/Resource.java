package com.vit.booking.model;

import java.util.Objects;

public class Resource {
    private final long resourceId;
    private final String resourceCode;
    private final String resourceName;
    private final String resourceType;
    private final int capacity;
    private final boolean active;

    public Resource(long resourceId, String resourceCode, String resourceName,
                    String resourceType, int capacity, boolean active) {
        this.resourceId = resourceId;
        this.resourceCode = Objects.requireNonNull(resourceCode, "resourceCode must not be null").trim();
        this.resourceName = Objects.requireNonNull(resourceName, "resourceName must not be null").trim();
        this.resourceType = Objects.requireNonNull(resourceType, "resourceType must not be null").trim();
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be greater than 0");
        }
        this.capacity = capacity;
        this.active = active;
    }

    public long getResourceId() { return resourceId; }
    public String getResourceCode() { return resourceCode; }
    public String getResourceName() { return resourceName; }
    public String getResourceType() { return resourceType; }
    public int getCapacity() { return capacity; }
    public boolean isActive() { return active; }
}