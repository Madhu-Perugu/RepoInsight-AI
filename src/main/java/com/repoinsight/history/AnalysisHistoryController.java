package com.repoinsight.history;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for browsing and managing saved AI analysis history.
 */
@RestController
@RequestMapping("/api/v1/history")
@Tag(name = "Analysis History", description = "Browse and manage saved AI audits, PR reviews, and Q&A")
public class AnalysisHistoryController {

    private final AnalysisHistoryStore historyStore;

    public AnalysisHistoryController(AnalysisHistoryStore historyStore) {
        this.historyStore = historyStore;
    }

    @GetMapping
    @Operation(summary = "List recent AI analysis history")
    public List<AnalysisHistoryEntry> listHistory(
            @RequestParam(required = false) String repository,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return historyStore.findRecent(repository, limit);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a history entry by ID")
    public ResponseEntity<Void> deleteHistory(@PathVariable long id) {
        int deleted = historyStore.deleteById(id);
        return deleted > 0 ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
