package com.caco.sitedocaco.features.events.repository;

import com.caco.sitedocaco.features.users.entity.User;
import com.caco.sitedocaco.features.events.entity.Event;
import com.caco.sitedocaco.features.events.entity.UserEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Modifying;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserEventRepository extends JpaRepository<UserEvent, UUID> {

    Optional<UserEvent> findByUserAndEvent(User user, Event event);

    // Páginação com ordenação por savedAt decrescente (mais recente primeiro)
    @Query("SELECT ue FROM UserEvent ue WHERE ue.user = :user AND ue.status != 'NOT_GOING' ORDER BY ue.savedAt DESC")
    Page<UserEvent> findByUserOrderBySavedAtDesc(@Param("user") User user, Pageable pageable);

    void deleteByUserAndEvent(User user, Event event);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM UserEvent ue WHERE ue.event.id = :eventId")
    void deleteByEventId(@Param("eventId") UUID eventId);
}
