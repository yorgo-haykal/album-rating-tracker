import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import apiClient from "../api/client";
import AlbumCard from "../components/AlbumCard";
import Navbar from "../components/Navbar";
import AlbumFilters from "../components/AlbumFilters";

function AlbumList() {
  const [albums, setAlbums] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  const [genreFilter, setGenreFilter] = useState("");
  const [artistFilter, setArtistFilter] = useState("");
  const [sortBy, setSortBy] = useState("dateAdded");
  const [order, setOrder] = useState("desc");


  const [filterOptions, setFilterOptions] = useState({ genres: [], artists: [] });

  // Bumped after a delete so the suggestions drop genres/artists that no longer exist.
  const [optionsVersion, setOptionsVersion] = useState(0);

  useEffect(() => {
    async function loadFilterOptions() {
      try {
        setFilterOptions(await apiClient('/albums/filter-options'));
      } catch {
        // Suggestions are a convenience; the filters still work without them.
      }
    }

    loadFilterOptions();
  }, [optionsVersion]);

  // Debounce the text filters so we don't fetch on every keystroke.
  const [debouncedGenre, setDebouncedGenre] = useState("");
  const [debouncedArtist, setDebouncedArtist] = useState("");

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedGenre(genreFilter.trim());
      setDebouncedArtist(artistFilter.trim());
    }, 300);
    return () => clearTimeout(timer);
  }, [genreFilter, artistFilter]);

  useEffect(() => {
    // Abort the in-flight request when filters change so a slow, stale
    // response can't overwrite a newer one.
    const controller = new AbortController();

    async function fetchAlbums() {
      setIsLoading(true);
      setError('');

      const params = new URLSearchParams();
      if (debouncedGenre) params.set('genre', debouncedGenre);
      if (debouncedArtist) params.set('artist', debouncedArtist);
      params.set('sortBy', sortBy);
      params.set('order', order);

      try {
        const data = await apiClient(`/albums?${params.toString()}`, {
          signal: controller.signal,
        });
        setAlbums(data);
        setIsLoading(false);
      } catch (err) {
        if (err.name === 'AbortError') return;
        setError(err.message);
        setIsLoading(false);
      }
    }

    fetchAlbums();
    return () => controller.abort();
  }, [debouncedGenre, debouncedArtist, sortBy, order]);

  function handleAlbumDeleted(deletedId) {
    setAlbums((prev) => prev.filter((album) => album.id !== deletedId));
    setOptionsVersion((v) => v + 1);
  }

  return (
    <div className="min-h-screen bg-slate-900">
      <Navbar />

      <div className="max-w-5xl mx-auto px-6 py-8">
        
        <AlbumFilters
          genreFilter={genreFilter}
          setGenreFilter={setGenreFilter}
          artistFilter={artistFilter}
          setArtistFilter={setArtistFilter}
          sortBy={sortBy}
          setSortBy={setSortBy}
          order={order}
          setOrder={setOrder}
          genreOptions={filterOptions.genres}
          artistOptions={filterOptions.artists}
        />

        {/* Content */}
        {isLoading && (
          <p className="text-slate-400 text-center py-12">Loading albums...</p>
        )}

        {error && (
          <p className="text-red-400 bg-red-950/50 border border-red-900 rounded-lg px-4 py-3">
            {error}
          </p>
        )}

        {!isLoading && !error && albums.length === 0 && (
          <div className="text-center py-16">
            <p className="text-slate-400 mb-4">No albums yet.</p>
            <Link
              to="/albums/add"
              className="text-blue-400 hover:text-blue-300 font-medium"
            >
              Add your first album
            </Link>
          </div>
        )}

        {!isLoading && !error && albums.length > 0 && (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {albums.map((album) => (
              <AlbumCard key={album.id} album={album} onDelete={handleAlbumDeleted} />
            ))}
          </div>
        )}
      </div>
    </div>
  );
  
}

export default AlbumList;