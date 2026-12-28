import { continueAsGuest } from "../api.js";
import { initAmbientNetwork } from "../components/ambient.js";

initAmbientNetwork();
document.querySelector("#guest").addEventListener("click", continueAsGuest);
