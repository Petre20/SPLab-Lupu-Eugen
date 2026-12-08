package com.example.footballtrainingplanner.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Composite: a block can contain exercise occurrences and nested blocks. */
public class TrainingBlock implements TrainingComponent {

    private final String name;
    private final List<TrainingComponent> components = new ArrayList<>();

    public TrainingBlock(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Block name must not be blank");
        }
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    public List<TrainingComponent> getComponents() {
        return List.copyOf(components);
    }

    public void addComponent(TrainingComponent component) {
        Objects.requireNonNull(component, "Training component is required");
        if (component == this || component instanceof TrainingBlock block && block.contains(this)) {
            throw new IllegalArgumentException("Training blocks must not form a cycle");
        }
        components.add(component);
    }

    public boolean removeComponent(TrainingComponent component) {
        return components.remove(component);
    }

    @Override
    public int getDurationMinutes() {
        return components.stream().mapToInt(TrainingComponent::getDurationMinutes).sum();
    }

    private boolean contains(TrainingComponent component) {
        for (TrainingComponent child : components) {
            if (child == component || child instanceof TrainingBlock block && block.contains(component)) {
                return true;
            }
        }
        return false;
    }
}
