package com.yorgohaykal.album_rating_tracker.repository;

import com.yorgohaykal.album_rating_tracker.entity.Album;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface AlbumRepository extends JpaRepository<Album, Long>, JpaSpecificationExecutor<Album> {

    Optional<Album> findByIdAndUserId(Long id, Long userId);
}
