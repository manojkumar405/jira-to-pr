package dev.manoj.jirato.pr.workflow;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WorkflowRepository extends JpaRepository<Workflow, UUID> {

    List<Workflow> findByStatusIn(List<dev.manoj.jirato.pr.model.WorkflowStatus> statuses);

    boolean existsByJiraTicketId(String jiraTicketId);
}
