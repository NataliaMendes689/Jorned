import { PodcastModel } from "./podcast-model";

/** Contrato entre service e controller: status HTTP e corpo da resposta. */
export interface PodcastTransferModel {
  statusCode: number;
  body: PodcastModel[];
}
