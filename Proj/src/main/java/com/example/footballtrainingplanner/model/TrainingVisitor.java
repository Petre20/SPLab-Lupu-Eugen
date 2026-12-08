package com.example.footballtrainingplanner.model;

/** Operations that dispatch on the different nodes of a training tree. */
public interface TrainingVisitor {

    void visit(TrainingPlan plan);

    void visit(TrainingWeek week);

    void visit(TrainingSession session);

    void visit(TrainingBlock block);

    void visit(SessionExercise exercise);
}
