package kr.ac.deu.lostfound;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public final class Requests {
    private Requests() {}
    public record Item(
            @NotBlank @Size(max=100) String title,
            @NotBlank @Size(max=900) String description,
            @Size(max=30) String color,
            @NotBlank @Size(max=20) String categoryId,
            @Size(max=20) String routeId,
            @Size(max=20) String storageId,
            @NotNull @PastOrPresent LocalDate foundDate) {}
    public record Report(
            @NotBlank @Size(max=100) String title,
            @NotBlank @Size(max=900) String description,
            @NotBlank @Size(max=20) String categoryId,
            @Size(max=20) String routeId,
            @NotNull @PastOrPresent LocalDate lostDate) {}
    public record Transfer(@NotBlank @Size(max=20) String toStorageId, @NotBlank @Size(max=300) String reason) {}
    public record Return(@NotBlank @Size(max=30) String reportId) {}
}
