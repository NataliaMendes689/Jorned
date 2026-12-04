import * as ClubsRepository from "../repositories/clubs-repository";
import * as HttpHelper from "../utils/http-helper";

export const getClubsService = async () => HttpHelper.ok(await ClubsRepository.findAllClubs());
