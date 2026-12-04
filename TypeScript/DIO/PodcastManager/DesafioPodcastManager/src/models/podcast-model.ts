/** Episódio de podcast em vídeo, como está gravado em `podcasts.json`. */
export interface PodcastModel {
  podcastName: string;
  episode: string;
  videoId: string;
  cover: string;
  link: string;
  categories: string[];
}
