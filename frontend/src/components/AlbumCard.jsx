import { useState } from 'react';
import apiClient from '../api/client';

const CRITERIA = [
  { key: 'songwritingScore', label: 'Songwriting' },
  { key: 'productionScore', label: 'Production' },
  { key: 'cohesionScore', label: 'Cohesion' },
  { key: 'tracklistScore', label: 'Tracklist' },
  { key: 'replayValueScore', label: 'Replay Value' },
  { key: 'emotionalImpactScore', label: 'Emotional Impact' },
];

function AlbumCard({ album , onDelete}) {
  const [isExpanded, setIsExpanded] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);
  const [coverFailed, setCoverFailed] = useState(false);

  async function handleDelete(e) {
    e.stopPropagation();

    const confirmed = window.confirm(`Delete "${album.title}" by ${album.artist}?`);
    if (!confirmed) return;

    setIsDeleting(true);
    try {
      await apiClient(`/albums/${album.id}`, { method: 'DELETE' });
      onDelete(album.id);
    } catch (err) {
      alert(`Failed to delete: ${err.message}`);
      setIsDeleting(false);
    }
  }

  return (
    <div
      onClick={() => setIsExpanded(!isExpanded)}
      className="bg-slate-800 rounded-lg p-5 border border-slate-700 hover:border-slate-600 transition-colors cursor-pointer relative"
    >
      <button
        onClick={handleDelete}
        disabled={isDeleting}
        className="absolute top-1 right-2 text-slate-500 hover:text-red-400 text-xs disabled:opacity-50"
        title="Delete album"
      >
        {isDeleting ? '...' : '✕'}
      </button>

      <div className="flex items-start justify-between gap-3 mb-2">
        {album.coverArtUrl && !coverFailed ? (
          <img
            src={album.coverArtUrl}
            alt={`${album.title} cover`}
            loading="lazy"
            onError={() => setCoverFailed(true)}
            className="w-16 h-16 rounded object-cover bg-slate-700 flex-shrink-0"
          />
        ) : (
          <div className="w-16 h-16 rounded bg-slate-700 flex items-center justify-center text-slate-500 text-2xl flex-shrink-0">
            ♪
          </div>
        )}
        <div className="flex-1 min-w-0">
          <h2 className="text-white font-semibold truncate">{album.title}</h2>
          <p className="text-slate-400 text-sm truncate">{album.artist}</p>
        </div>
        <span className="bg-blue-600 text-white text-sm font-bold px-2 py-1 rounded">
          {album.weightedTotal}
        </span>
      </div>

      <div className="flex items-center justify-between">
        <div className="flex gap-2 text-xs text-slate-500">
          {album.genre && <span>{album.genre}</span>}
          {album.releaseYear && <span>· {album.releaseYear}</span>}
        </div>
        <span className="text-slate-500 text-xs">
          {isExpanded ? '▲ hide scores' : '▼ show scores'}
        </span>
      </div>

      {isExpanded && (
        <div className="mt-4 pt-4 border-t border-slate-700 space-y-2">
          {CRITERIA.map(({ key, label }) => (
            <div key={key} className="flex items-center justify-between text-sm">
              <span className="text-slate-400">{label}</span>
              <div className="flex items-center gap-2 flex-1 max-w-[60%] ml-4">
                <div className="flex-1 h-1.5 bg-slate-700 rounded-full overflow-hidden">
                  <div
                    className="h-full bg-blue-500 rounded-full"
                    style={{ width: `${(album[key] / 10) * 100}%` }}
                  />
                </div>
                <span className="text-white font-medium w-8 text-right">
                  {album[key]}
                </span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export default AlbumCard;