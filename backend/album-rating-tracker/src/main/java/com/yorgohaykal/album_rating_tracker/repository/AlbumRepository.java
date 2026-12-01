package com.yorgohaykal.album_rating_tracker.repository;

import com.yorgohaykal.album_rating_tracker.entity.Album;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AlbumRepository extends JpaRepository<Album, Long>, JpaSpecificationExecutor<Album> {

    Optional<Album> findByIdAndUserId(Long id, Long userId);

    @Query("SELECT DISTINCT a.genre FROM Album a WHERE a.user.id = :userId AND a.genre IS NOT NULL")
    List<String> findDistinctGenres(@Param("userId") Long userId);

    @Query("SELECT DISTINCT a.artist FROM Album a WHERE a.user.id = :userId")
    List<String> findDistinctArtists(@Param("userId") Long userId);
}
