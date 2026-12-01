package com.yorgohaykal.album_rating_tracker.controller;

import com.yorgohaykal.album_rating_tracker.dto.AlbumFilterOptions;
import com.yorgohaykal.album_rating_tracker.dto.AlbumResponse;
import com.yorgohaykal.album_rating_tracker.dto.CreateAlbumRequest;
import com.yorgohaykal.album_rating_tracker.entity.Album;
import com.yorgohaykal.album_rating_tracker.entity.AppUser;
import com.yorgohaykal.album_rating_tracker.entity.ScoringWeights;
import com.yorgohaykal.album_rating_tracker.exception.NotFoundException;
import com.yorgohaykal.album_rating_tracker.repository.AlbumRepository;
import com.yorgohaykal.album_rating_tracker.repository.ScoringWeightsRepository;
import com.yorgohaykal.album_rating_tracker.service.MusicBrainzService;
import com.yorgohaykal.album_rating_tracker.service.ScoringService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

@RestController
@AllArgsConstructor
public class AlbumController {

    private final AlbumRepository albumRepository;
    private final ScoringWeightsRepository scoringWeightsRepository;
    private final ScoringService scoringService;

    @GetMapping("/api/albums")
    public List<AlbumResponse> getAlbums(
            Authentication authentication,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String artist,
            @RequestParam(defaultValue = "dateAdded") String sortBy,
            @RequestParam(defaultValue = "desc") String order
    ) {
        Long userId = (Long) authentication.getPrincipal();

        Specification<Album> spec = (root, query, cb) -> cb.equal(root.get("user").get("id"), userId);
        if (genre != null && !genre.isBlank()) {
            String genreLower = genre.trim().toLowerCase();
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("genre")), genreLower));
        }
        if (artist != null && !artist.isBlank()) {
            String pattern = "%" + escapeLike(artist.trim().toLowerCase()) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("artist")), pattern, '\\'));
        }

        List<Album> albums = albumRepository.findAll(spec);

        ScoringWeights weights = scoringWeightsRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException(
                        "No scoring weights found for user " + userId));

        List<AlbumResponse> responses =  albums.stream()
                .map(album -> toResponse(album, weights))
                .collect(Collectors.toList());

        sortResponses(responses, sortBy, order);

        return responses;
    }

    @GetMapping("/api/albums/filter-options")
    public AlbumFilterOptions getFilterOptions(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();

        return new AlbumFilterOptions(
                distinctSorted(albumRepository.findDistinctGenres(userId)),
                distinctSorted(albumRepository.findDistinctArtists(userId))
        );
    }

    @Transactional
    @PostMapping("/api/albums")
    public ResponseEntity<AlbumResponse> createAlbum(
            @Valid @RequestBody CreateAlbumRequest request,
            Authentication authentication
    ) {
        Long userId = (Long) authentication.getPrincipal();

        // Resolve the weights before saving so a failure can't leave an album behind.
        ScoringWeights weights = scoringWeightsRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException(
                        "No scoring weights found for user " + userId));

        AppUser userRef = new AppUser();
        userRef.setId(userId);

        Album album = new Album();
        album.setUser(userRef);
        album.setTitle(request.getTitle());
        album.setArtist(request.getArtist());
        album.setGenre(request.getGenre());
        album.setReleaseYear(request.getReleaseYear());
        album.setMusicbrainzId(request.getMusicbrainzId());
        album.setSongwritingScore(request.getSongwritingScore());
        album.setProductionScore(request.getProductionScore());
        album.setCohesionScore(request.getCohesionScore());
        album.setTracklistScore(request.getTracklistScore());
        album.setReplayValueScore(request.getReplayValueScore());
        album.setEmotionalImpactScore(request.getEmotionalImpactScore());

        Album savedAlbum = albumRepository.save(album);

        return ResponseEntity.status(201).body(toResponse(savedAlbum, weights));
    }

    @DeleteMapping("/api/albums/{id}")
    public ResponseEntity<Void> deleteAlbum(
            @PathVariable Long id,
            Authentication authentication
    ) {
        Long userId = (Long) authentication.getPrincipal();

        Album album = albumRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Album not found"));

        albumRepository.delete(album);

        return ResponseEntity.noContent().build();
    }

    private AlbumResponse toResponse(Album album, ScoringWeights weights) {
        AlbumResponse response = new AlbumResponse();
        response.setId(album.getId());
        response.setTitle(album.getTitle());
        response.setArtist(album.getArtist());
        response.setGenre(album.getGenre());
        response.setReleaseYear(album.getReleaseYear());
        if (album.getMusicbrainzId() != null) {
            response.setCoverArtUrl(MusicBrainzService.coverArtUrl(album.getMusicbrainzId()));
        }
        response.setDateAdded(album.getDateAdded());
        response.setSongwritingScore(album.getSongwritingScore());
        response.setProductionScore(album.getProductionScore());
        response.setCohesionScore(album.getCohesionScore());
        response.setTracklistScore(album.getTracklistScore());
        response.setReplayValueScore(album.getReplayValueScore());
        response.setEmotionalImpactScore(album.getEmotionalImpactScore());
        response.setWeightedTotal(scoringService.calculateWeightedTotal(album, weights));
        return response;
    }

    // Case-insensitive de-duplication so "rock" and "Rock" show up as one suggestion.
    private static List<String> distinctSorted(List<String> values) {
        TreeMap<String, String> byLowerCase = new TreeMap<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                byLowerCase.putIfAbsent(value.trim().toLowerCase(), value.trim());
            }
        }
        return new ArrayList<>(byLowerCase.values());
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private void sortResponses(List<AlbumResponse> responses, String sortBy, String order) {
        Comparator<AlbumResponse> comparator = switch (sortBy) {
            case "score" -> Comparator.comparing(AlbumResponse::getWeightedTotal);
            case "artist" -> Comparator.comparing(AlbumResponse::getArtist, String.CASE_INSENSITIVE_ORDER);
            case "genre" -> Comparator.comparing(r -> r.getGenre() == null ? "" : r.getGenre(),
                    String.CASE_INSENSITIVE_ORDER
            );
            default -> Comparator.comparing(AlbumResponse::getDateAdded);
        };

        if ("desc".equalsIgnoreCase(order)) {
            comparator = comparator.reversed();
        }

        responses.sort(comparator);
    }

}
