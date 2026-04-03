package com.post_hub.audit_service.repository;

import com.post_hub.audit_service.entity.ActionLog;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ActionLogRepository extends JpaRepository<ActionLog, Integer>, JpaSpecificationExecutor<ActionLog> {

    Optional<ActionLog> findByIdAndUserId(Integer logId, Integer userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update ActionLog a set a.isRead = true where a.id in ?1")
    int setIsReadEqualsTrue(List<Integer> ids);
}
