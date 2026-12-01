package com.yorgohaykal.album_rating_tracker.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@AllArgsConstructor
@Getter
public class AlbumFilterOptions {

    private List<String> genres;
    private List<String> artists;

}
