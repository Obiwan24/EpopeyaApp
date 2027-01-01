package com.example.epopeyaap.dto;

import com.example.epopeyaap.enums.TipoMutacion;

import java.util.List;
import java.util.UUID;

public record SyncPushResponse(
        List<UUID> appliedMutationIds,
        List<SyncConflictDto> conflicts,
        TeamSnapshotResponse snapshot
) {
    public record SyncConflictDto(
            UUID mutationId,
            TipoMutacion tipo,
            String mensaje
    ) {
    }
}
