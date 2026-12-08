package com.example.footballtrainingplanner.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Persistent Composite base for blocks and exercise occurrences. */
@Entity
@Table(name = "training_components")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "component_type", length = 20)
public abstract class TrainingComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_block_id")
    private TrainingBlock parentBlock;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id")
    private TrainingSession session;

    @Column(nullable = false)
    private int position;

    public Long getId() {
        return id;
    }

    public TrainingBlock getParentBlock() {
        return parentBlock;
    }

    public TrainingSession getSession() {
        return session;
    }

    void attachToBlock(TrainingBlock block, int position) {
        requireUnattached();
        this.parentBlock = block;
        this.position = position;
    }

    void attachToSession(TrainingSession session, int position) {
        requireUnattached();
        this.session = session;
        this.position = position;
    }

    void detach() {
        parentBlock = null;
        session = null;
    }

    void setPosition(int position) {
        this.position = position;
    }

    private void requireUnattached() {
        if (parentBlock != null || session != null) {
            throw new IllegalArgumentException("Training component already belongs to a block or session");
        }
    }

    public abstract void accept(TrainingVisitor visitor);

    public abstract String getName();

    public abstract int getDurationMinutes();
}
