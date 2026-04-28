package com.bpmnworkflow.controller;

import com.bpmnworkflow.dto.StartRequestDTO;
import com.bpmnworkflow.dto.TaskActionDTO;
import com.bpmnworkflow.dto.TaskResponseDTO;
import com.bpmnworkflow.repository.FilingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/filing")
@RequiredArgsConstructor
@Slf4j
public class FilingController {

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private TaskService taskService;

    private final HistoryService historyService; // ✅ For audit trail
    private final FilingRepository filingRepository;

    @PostMapping("/start")
    public Map<String, String> start(@RequestBody StartRequestDTO dto) {

        Map<String, Object> vars = new HashMap<>();
        vars.put("fileName", dto.getFileName());
        vars.put("filePath", dto.getFilePath());

        ProcessInstance pi = runtimeService.startProcessInstanceByKey( "filingProcess", vars);

        return Map.of(
                "processInstanceId", pi.getId(),
                "status", "WORKFLOW_STARTED"
        );
    }

    @GetMapping("/tasks/{group}")
    public List<TaskResponseDTO> getTasks(@PathVariable String group) {
        List<Task> tasks = taskService.createTaskQuery().taskCandidateGroup(group).list();
        List<TaskResponseDTO> response = new ArrayList<> ();

        for (Task task : tasks) {
            response.add(new TaskResponseDTO(
                    task.getId(),
                    task.getName(),
                    task.getProcessInstanceId()
            ));
        }
        log.info("=== Found {} tasks for group: {}", tasks.size(), group);


        return response;
    }

    @PostMapping("/tasks/complete")
    public String complete(@RequestBody TaskActionDTO dto) {

        log.info("=== Completing task {} with decision {}", dto.getTaskId(), dto.getDecision());

        Map<String, Object> vars = new HashMap<> ();
        vars.put("decision", dto.getDecision());

        taskService.complete(dto.getTaskId(), vars);

        return "DONE";
    }

    // GET WORKFLOW STATUS + AUDIT TRAIL

    @GetMapping("/status/{processInstanceId}")
    public Map<String, Object> getStatus(@PathVariable String processInstanceId) {
        Map<String, Object> result = new HashMap<>();

        // Check if process is still running
        ProcessInstance pi = runtimeService.createProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();

        if (pi != null) {
            result.put("status", "RUNNING");

            // What step is it at right now?
            List<Task> activeTasks = taskService.createTaskQuery()
                    .processInstanceId(processInstanceId)
                    .list();

            if (!activeTasks.isEmpty()) {
                result.put("currentStep", activeTasks.get(0).getName());
            } else {
                result.put("currentStep", "Service task running (async)");
            }
        } else {
            result.put("status", "COMPLETED or ENDED");
            result.put("currentStep", "-");
        }

        // ✅ Get completed steps from Flowable history
        // This is the audit trail — every step that ran is recorded in ACT_HI_ACTINST
        List<String> completedSteps = historyService
                .createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId)
                .finished()
                .orderByHistoricActivityInstanceStartTime().asc()
                .list()
                .stream()
                .map( HistoricActivityInstance::getActivityName)
                .filter(name -> name != null && !name.isBlank())
                .collect( Collectors.toList());

        result.put("completedSteps", completedSteps);

        // Get SARB ref from our DB if process completed
        filingRepository.findAll().stream()
                .filter(f -> f.getSarbReference() != null)
                .findFirst()
                .ifPresent(f -> result.put("sarbReference", f.getSarbReference()));

        return result;
    }

    @GetMapping(value = "/workflow-xml", produces = "application/xml")
    public String getWorkflowXml() throws Exception {
        var is = getClass().getResourceAsStream("/processes/filingProcess.bpmn20.xml");
        if (is == null) {
            // Try alternative name
            is = getClass().getResourceAsStream("/processes/filing-process.bpmn");
        }
        return is != null ? new String(is.readAllBytes()) : "<error>BPMN not found</error>";
    }
}
