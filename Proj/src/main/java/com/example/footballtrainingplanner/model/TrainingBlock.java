package com.example.footballtrainingplanner.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

/** Composite: a block can contain exercise occurrences and nested blocks. */
@Entity
@DiscriminatorValue("BLOCK")
public class TrainingBlock extends TrainingComponent {

    @Column(length = 255)
    private String name;

    @OneToMany(mappedBy = "parentBlock", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<TrainingComponent> components = new ArrayList<>();

    protected TrainingBlock() {
    }

    @Override
    public void accept(TrainingVisitor visitor) {
        visitor.visit(this);
    }

    public TrainingBlock(String name) {
        updateName(name);
    }

    public void updateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Block name must not be blank");
        }
        if (name.length() > 255) {
            throw new IllegalArgumentException("Block name must not exceed 255 characters");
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
        component.attachToBlock(this, components.size());
        components.add(component);
    }

    public boolean removeComponent(TrainingComponent component) {
        if (!components.remove(component)) {
            return false;
        }
        component.detach();
        for (int i = 0; i < components.size(); i++) {
            components.get(i).setPosition(i);
        }
        return true;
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
