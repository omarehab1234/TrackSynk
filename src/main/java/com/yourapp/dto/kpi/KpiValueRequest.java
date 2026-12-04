
package com.yourapp.dto.kpi;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public class KpiValueRequest {

    @NotNull(message = "Please select a KPI")
    private UUID kpiId;

    @NotNull(message = "Actual value is required")
    @DecimalMin(value = "0.0", message = "Value cannot be negative")
    private BigDecimal value;

    @NotNull(message = "Recording date is required")
    private LocalDate recordedAt;

    @Size(max = 1000, message = "Comment cannot exceed 1000 characters")
    private String comment;

    public UUID getKpiId() {
        return kpiId;
    }

    public void setKpiId(UUID kpiId) {
        this.kpiId = kpiId;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public LocalDate getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDate recordedAt) {
        this.recordedAt = recordedAt;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
