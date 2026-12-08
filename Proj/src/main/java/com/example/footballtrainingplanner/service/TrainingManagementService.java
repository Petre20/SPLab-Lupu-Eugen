package com.example.footballtrainingplanner.service;

import java.util.List;

import com.example.footballtrainingplanner.dto.*;
import com.example.footballtrainingplanner.exception.ExerciseNotFoundException;
import com.example.footballtrainingplanner.exception.ResourceConflictException;
import com.example.footballtrainingplanner.exception.TrainingResourceNotFoundException;
import com.example.footballtrainingplanner.model.*;
import com.example.footballtrainingplanner.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Maps responses inside transactions, with Open EntityManager in View disabled. */
@Service
@Transactional(readOnly = true)
public class TrainingManagementService {

    private final TrainingPlanRepository plans;
    private final TrainingWeekRepository weeks;
    private final TrainingSessionRepository sessions;
    private final TrainingBlockRepository blocks;
    private final SessionExerciseRepository sessionExercises;
    private final ExerciseRepository exercises;

    public TrainingManagementService(TrainingPlanRepository plans, TrainingWeekRepository weeks,
                                     TrainingSessionRepository sessions, TrainingBlockRepository blocks,
                                     SessionExerciseRepository sessionExercises, ExerciseRepository exercises) {
        this.plans = plans;
        this.weeks = weeks;
        this.sessions = sessions;
        this.blocks = blocks;
        this.sessionExercises = sessionExercises;
        this.exercises = exercises;
    }

    public List<TrainingPlanResponse> listPlans() {
        return plans.findAll(Sort.by("id")).stream().map(TrainingPlanResponse::from).toList();
    }

    public TrainingStatistics getPlanStatistics(Long id) {
        TrainingStatisticsVisitor visitor = new TrainingStatisticsVisitor();
        plan(id).accept(visitor);
        return visitor.result();
    }

    public TrainingPlanResponse getPlan(Long id) {
        return TrainingPlanResponse.from(plan(id));
    }

    @Transactional
    public TrainingPlanResponse createPlan(TrainingPlanRequest request) {
        return TrainingPlanResponse.from(plans.save(new TrainingPlan(request.name())));
    }

    @Transactional
    public TrainingPlanResponse updatePlan(Long id, TrainingPlanRequest request) {
        TrainingPlan plan = plan(id);
        plan.updateName(request.name());
        return TrainingPlanResponse.from(plan);
    }

    @Transactional
    public void deletePlan(Long id) {
        plans.delete(plan(id));
    }

    public List<TrainingWeekResponse> listWeeks(Long planId) {
        return plan(planId).getWeeks().stream().map(TrainingWeekResponse::from).toList();
    }

    public TrainingStatistics getWeekStatistics(Long id) {
        TrainingStatisticsVisitor visitor = new TrainingStatisticsVisitor();
        week(id).accept(visitor);
        return visitor.result();
    }

    public TrainingWeekResponse getWeek(Long id) {
        return TrainingWeekResponse.from(week(id));
    }

    @Transactional
    public TrainingWeekResponse createWeek(Long planId, TrainingWeekRequest request) {
        TrainingPlan plan = plan(planId);
        if (weeks.existsByPlanIdAndWeekNumber(planId, request.weekNumber())) {
            throw new ResourceConflictException("Week number already exists in this plan");
        }
        TrainingWeek week = new TrainingWeek(request.weekNumber());
        plan.addWeek(week);
        return TrainingWeekResponse.from(weeks.save(week));
    }

    @Transactional
    public TrainingWeekResponse updateWeek(Long id, TrainingWeekRequest request) {
        TrainingWeek week = week(id);
        if (weeks.existsByPlanIdAndWeekNumberAndIdNot(week.getPlan().getId(), request.weekNumber(), id)) {
            throw new ResourceConflictException("Week number already exists in this plan");
        }
        week.updateWeekNumber(request.weekNumber());
        return TrainingWeekResponse.from(week);
    }

    @Transactional
    public void deleteWeek(Long id) {
        TrainingWeek week = week(id);
        week.getPlan().removeWeek(week);
    }

    public List<TrainingSessionResponse> listSessions(Long weekId) {
        return week(weekId).getSessions().stream().map(TrainingSessionResponse::from).toList();
    }

    public TrainingStatistics getSessionStatistics(Long id) {
        TrainingStatisticsVisitor visitor = new TrainingStatisticsVisitor();
        session(id).accept(visitor);
        return visitor.result();
    }

    public TrainingSessionResponse getSession(Long id) {
        return TrainingSessionResponse.from(session(id));
    }

    @Transactional
    public TrainingSessionResponse createSession(Long weekId, TrainingSessionRequest request) {
        TrainingWeek week = week(weekId);
        TrainingSession session = new TrainingSession(request.name(), request.scheduledAt(), request.objective());
        week.addSession(session);
        return TrainingSessionResponse.from(sessions.save(session));
    }

    @Transactional
    public TrainingSessionResponse updateSession(Long id, TrainingSessionRequest request) {
        TrainingSession session = session(id);
        session.updateDetails(request.name(), request.scheduledAt(), request.objective());
        return TrainingSessionResponse.from(session);
    }

    @Transactional
    public TrainingSessionResponse publishSession(Long id) {
        TrainingSession session = session(id);
        session.publish();
        return TrainingSessionResponse.from(session);
    }

    @Transactional
    public void deleteSession(Long id) {
        TrainingSession session = session(id);
        session.getWeek().removeSession(session);
    }

    public List<TrainingComponentResponse> listBlocks(Long sessionId) {
        return session(sessionId).getBlocks().stream().map(TrainingComponentResponse::from).toList();
    }

    public TrainingComponentResponse getBlock(Long id) {
        return TrainingComponentResponse.from(block(id));
    }

    @Transactional
    public TrainingComponentResponse createBlock(Long sessionId, TrainingBlockRequest request) {
        TrainingSession session = session(sessionId);
        TrainingBlock block = new TrainingBlock(request.name());
        session.addBlock(block);
        return TrainingComponentResponse.from(blocks.save(block));
    }

    @Transactional
    public TrainingComponentResponse createSubBlock(Long blockId, TrainingBlockRequest request) {
        TrainingBlock parent = block(blockId);
        TrainingBlock child = new TrainingBlock(request.name());
        parent.addComponent(child);
        return TrainingComponentResponse.from(blocks.save(child));
    }

    @Transactional
    public TrainingComponentResponse updateBlock(Long id, TrainingBlockRequest request) {
        TrainingBlock block = block(id);
        block.updateName(request.name());
        return TrainingComponentResponse.from(block);
    }

    @Transactional
    public void deleteBlock(Long id) {
        TrainingBlock block = block(id);
        if (block.getParentBlock() != null) {
            block.getParentBlock().removeComponent(block);
        } else {
            block.getSession().removeBlock(block);
        }
    }

    public TrainingComponentResponse getSessionExercise(Long id) {
        return TrainingComponentResponse.from(sessionExercise(id));
    }

    @Transactional
    public TrainingComponentResponse createSessionExercise(Long blockId, SessionExerciseRequest request) {
        TrainingBlock block = block(blockId);
        SessionExercise occurrence = new SessionExercise(exercise(request.exerciseId()), request.durationMinutes());
        block.addComponent(occurrence);
        return TrainingComponentResponse.from(sessionExercises.save(occurrence));
    }

    @Transactional
    public TrainingComponentResponse updateSessionExercise(Long id, SessionExerciseRequest request) {
        SessionExercise occurrence = sessionExercise(id);
        occurrence.updateDetails(exercise(request.exerciseId()), request.durationMinutes());
        return TrainingComponentResponse.from(occurrence);
    }

    @Transactional
    public void deleteSessionExercise(Long id) {
        SessionExercise occurrence = sessionExercise(id);
        occurrence.getParentBlock().removeComponent(occurrence);
    }

    private TrainingPlan plan(Long id) {
        return plans.findById(id).orElseThrow(() -> new TrainingResourceNotFoundException("Training plan", id));
    }

    private TrainingWeek week(Long id) {
        return weeks.findById(id).orElseThrow(() -> new TrainingResourceNotFoundException("Training week", id));
    }

    private TrainingSession session(Long id) {
        return sessions.findById(id).orElseThrow(() -> new TrainingResourceNotFoundException("Training session", id));
    }

    private TrainingBlock block(Long id) {
        return blocks.findById(id).orElseThrow(() -> new TrainingResourceNotFoundException("Training block", id));
    }

    private SessionExercise sessionExercise(Long id) {
        return sessionExercises.findById(id)
                .orElseThrow(() -> new TrainingResourceNotFoundException("Session exercise", id));
    }

    private Exercise exercise(Long id) {
        return exercises.findById(id).orElseThrow(() -> new ExerciseNotFoundException(id));
    }
}
