import { Router } from "express";
import * as ClubsController from "./controllers/clubs-controller";
import * as PlayersController from "./controllers/players-controller";

const router = Router();

router.get("/players", PlayersController.getPlayers);
router.get("/players/:id", PlayersController.getPlayerById);
router.post("/players", PlayersController.postPlayer);
router.patch("/players/:id", PlayersController.updatePlayer);
router.delete("/players/:id", PlayersController.deletePlayer);

router.get("/clubs", ClubsController.getClubs);

export default router;
