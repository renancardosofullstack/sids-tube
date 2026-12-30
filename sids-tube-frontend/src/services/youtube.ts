const ID_YOUTUBE =
  /(?:youtube\.com\/(?:watch\?(?:[^#]*&)?v=|embed\/|shorts\/|live\/|v\/)|youtu\.be\/)([\w-]{11})/;

export function getYoutubeId(url?: string | null): string | null {
  return url?.match(ID_YOUTUBE)?.[1] ?? null;
}

export function getThumbnail(url?: string | null, thumbnail?: string | null): string | null {
  if (thumbnail) return thumbnail;
  const id = getYoutubeId(url);
  return id ? `https://img.youtube.com/vi/${id}/hqdefault.jpg` : null;
}
