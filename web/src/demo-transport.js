import { decodeWandNotification } from "./wand-protocol.js";

const encoder = new TextEncoder();

function spellPacket(name) {
  const nameBytes = encoder.encode(name);
  if (nameBytes.length > 255) throw new RangeError("Demo spell name is too long.");
  const packet = new Uint8Array(4 + nameBytes.length);
  packet[0] = 0x24;
  packet[3] = nameBytes.length;
  packet.set(nameBytes, 4);
  return packet;
}

export class SimulatedWandTransport {
  constructor() {
    this.connected = false;
    this.name = "MCW-DEMO (SIMULATED)";
    this.onState = () => {};
    this.onEvent = () => {};
  }

  async connect() {
    this.connected = true;
    this.onState({ status: "connected", message: "SIMULATED wand connected. No Bluetooth hardware is in use.", name: this.name, simulated: true });
    return { name: this.name, simulated: true };
  }

  async disconnect() {
    this.connected = false;
    this.onState({ status: "disconnected", message: "SIMULATED wand disconnected.", name: "", simulated: true });
  }

  async cast(name) {
    if (!this.connected) throw new Error("Connect the SIMULATED wand first.");
    this.onEvent({ ...decodeWandNotification(spellPacket(name)), simulated: true });
  }

  async reconnect() {
    this.connected = false;
    this.onState({ status: "reconnect-required", message: "SIMULATED connection was interrupted. Tap reconnect to restore it.", simulated: true });
    return this.connect();
  }
}
