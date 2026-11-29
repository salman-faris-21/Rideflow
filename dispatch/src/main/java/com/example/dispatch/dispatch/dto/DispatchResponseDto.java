package com.example.dispatch.dispatch.dto;

import com.example.dispatch.dispatch.DispatchStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DispatchResponseDto {

    private UUID dispatchId;
    private UUID rideId;
    private DispatchStatus status;
    private Integer attemptCount;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
}