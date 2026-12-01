package com.yorgohaykal.album_rating_tracker.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CreateAlbumRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 255, message = "Title must be at most 255 characters")
    private String title;

    @NotBlank(message = "Artist is required")
    @Size(max = 255, message = "Artist must be at most 255 characters")
    private String artist;

    @Size(max = 100, message = "Genre must be at most 100 characters")
    private String genre;

    @Pattern(
            regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
            message = "MusicBrainz id must be a valid UUID"
    )
    private String musicbrainzId;

    @Min(value = 1000, message = "Release year must be 1000 or later")
    @Max(value = 9999, message = "Release year must be at most 9999")
    private Integer releaseYear;

    @NotNull(message = "Songwriting score is required")
    @DecimalMin(value = "0.0", message = "Score must be at least 0")
    @DecimalMax(value = "10.0", message = "Score must be at most 10")
    private BigDecimal songwritingScore;

    @NotNull(message = "Production score is required")
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "10.0")
    private BigDecimal productionScore;

    @NotNull(message = "Cohesion score is required")
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "10.0")
    private BigDecimal cohesionScore;

    @NotNull(message = "Tracklist score is required")
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "10.0")
    private BigDecimal tracklistScore;

    @NotNull(message = "Replay value score is required")
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "10.0")
    private BigDecimal replayValueScore;

    @NotNull(message = "Emotional impact score is required")
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "10.0")
    private BigDecimal emotionalImpactScore;

}
