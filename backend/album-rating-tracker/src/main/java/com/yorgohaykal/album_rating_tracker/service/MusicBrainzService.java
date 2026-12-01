package com.yorgohaykal.album_rating_tracker.service;

import com.yorgohaykal.album_rating_tracker.dto.AlbumSearchResult;
import com.yorgohaykal.album_rating_tracker.exception.TooManyRequestsException;
import com.yorgohaykal.album_rating_tracker.exception.UpstreamServiceException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class MusicBrainzService {

    private static final String MUSICBRAINZ_BASE_URL = "https://musicbrainz.org/ws/2/release-group";
    private static final String COVER_ART_BASE_URL = "https://coverartarchive.org/release-group";
    private static final String USER_AGENT = "AlbumRatingTracker/1.0 ( https://github.com/yorgo-haykal/album-rating-tracker )";

    private static final int TIMEOUT_MS = 5000;

    // MusicBrainz allows about one request per second per IP, so space our calls out.
    private static final long MIN_INTERVAL_MS = 1100;
    private static final long MAX_QUEUE_WAIT_MS = 5000;

    private long nextSlotAtMs = 0;

    public static String coverArtUrl(String musicbrainzId) {
        return COVER_ART_BASE_URL + "/" + musicbrainzId + "/front-250";
    }

    private final RestTemplate restTemplate = createRestTemplate();

    private static RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(TIMEOUT_MS);
        factory.setReadTimeout(TIMEOUT_MS);
        return new RestTemplate(factory);
    }

    // Inside a quoted Lucene phrase only backslash and double quote are special.
    private static String escapePhrase(String value) {
        return value.trim().replace("\\", "\\\\").replace("\"", "\\\"");
    }

    // Reserves the next free time slot and sleeps until it arrives. Calls queue up in
    // order, but a queue longer than MAX_QUEUE_WAIT_MS is rejected instead of piling up.
    private void awaitSlot() {
        long waitMs;
        synchronized (this) {
            long now = System.currentTimeMillis();
            long slot = Math.max(now, nextSlotAtMs);
            waitMs = slot - now;
            if (waitMs > MAX_QUEUE_WAIT_MS) {
                throw new TooManyRequestsException("Too many searches at once, please wait a few seconds and try again");
            }
            nextSlotAtMs = slot + MIN_INTERVAL_MS;
        }

        if (waitMs > 0) {
            try {
                Thread.sleep(waitMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new UpstreamServiceException("Search was interrupted, please try again", e);
            }
        }
    }

    public List<AlbumSearchResult> search(String albumTitle, String artist) {
        StringBuilder queryBuilder = new StringBuilder();

        if (albumTitle != null && !albumTitle.isBlank()) {
            queryBuilder.append("releasegroup:\"").append(escapePhrase(albumTitle)).append("\"");
        }

        if (artist != null && !artist.isBlank()) {
            if (!queryBuilder.isEmpty()) {
                queryBuilder.append(" AND ");
            }
            queryBuilder.append("artist:\"").append(escapePhrase(artist)).append("\"");
        }

        if (queryBuilder.isEmpty()) {
            throw new IllegalArgumentException("Provide an album title or an artist to search");
        }

        String luceneQuery = queryBuilder.toString();

        URI uri = UriComponentsBuilder.fromUriString(MUSICBRAINZ_BASE_URL)
                .queryParam("query", luceneQuery)
                .queryParam("fmt", "json")
                .queryParam("limit", 10)
                .build()
                .encode()
                .toUri();

        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", USER_AGENT);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        awaitSlot();

        try {
            ResponseEntity<Map> response = restTemplate.exchange(uri, HttpMethod.GET, entity, Map.class);
            return parseResults(response.getBody());
        } catch (HttpServerErrorException.ServiceUnavailable e) {
            // MusicBrainz answers 503 when it is rate limiting us.
            throw new TooManyRequestsException("MusicBrainz is busy, please wait a few seconds and try again");
        } catch (RestClientException e) {
            throw new UpstreamServiceException("MusicBrainz is unavailable, please try again later", e);
        }
    }

    private List<AlbumSearchResult> parseResults(Map<String, Object> body) {
        List<AlbumSearchResult> results = new ArrayList<>();

        if (body == null || !body.containsKey("release-groups")) {
            return results;
        }

        List<Map<String, Object>> releaseGroups = (List<Map<String, Object>>) body.get("release-groups");

        for (Map<String, Object> rg : releaseGroups) {
            String mbid = (String) rg.get("id");
            String title = (String) rg.get("title");

            String artist = extractArtistName(rg);
            Integer releaseYear = extractReleaseYear(rg);
            String coverArtUrl = coverArtUrl(mbid);

            results.add(new AlbumSearchResult(mbid, title, artist, releaseYear, coverArtUrl));
        }

        return results;
    }

    private String extractArtistName(Map<String, Object> releaseGroup) {
        List<Map<String, Object>> artistCredit = (List<Map<String, Object>>) releaseGroup.get("artist-credit");
        if (artistCredit == null || artistCredit.isEmpty()) {
            return "Unknown Artist";
        }
        return (String) artistCredit.getFirst().get("name");
    }

    private Integer extractReleaseYear(Map<String, Object> releaseGroup) {
        String firstReleaseDate = (String) releaseGroup.get("first-release-date");
        if (firstReleaseDate == null || firstReleaseDate.isBlank()) {
            return null;
        }
        try {
            // MusicBrainz dates come as "YYYY", "YYYY-MM", or "YYYY-MM-DD"
            return Integer.parseInt(firstReleaseDate.substring(0, 4));
        } catch (Exception e) {
            return null;
        }
    }
}
