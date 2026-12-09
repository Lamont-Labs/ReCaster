import test from "node:test";
import assert from "node:assert/strict";
import { BrowserWandTransport, getBrowserBleAvailability, WAND_REQUEST_OPTIONS } from "../src/wand-transport.js";
import { SimulatedWandTransport } from "../src/demo-transport.js";
import { WAND_PROTOCOL } from "../src/wand-protocol.js";

class MockCharacteristic extends EventTarget {
  constructor({ notify = false, writeWithoutResponse = false, value = null } = {}) {
    super();
    this.properties = { notify, writeWithoutResponse };
    this.value = value;
    this.started = false;
    this.writes = [];
  }

  async startNotifications() {
    this.started = true;
    return this;
  }

  async readValue() {
    return this.value ?? new DataView(Uint8Array.of(71).buffer);
  }

  async writeValueWithoutResponse(bytes) {
    this.writes.push([...bytes]);
  }

  notify(bytes) {
    this.value = new DataView(bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength));
    this.dispatchEvent(new Event("characteristicvaluechanged"));
  }
}

class MockService {
  constructor(characteristics) {
    this.characteristics = characteristics;
  }

  async getCharacteristic(uuid) {
    const characteristic = this.characteristics.get(uuid);
    if (!characteristic) throw new Error(`Missing characteristic ${uuid}`);
    return characteristic;
  }
}

function createEnvironment({ name = "MCW-TEST", missingBattery = false } = {}) {
  const notify = new MockCharacteristic({ notify: true });
  const writer = new MockCharacteristic({ writeWithoutResponse: true });
  const battery = new MockCharacteristic({
    value: new DataView(Uint8Array.of(82).buffer),
  });
  const wandService = new MockService(new Map([
    [WAND_PROTOCOL.notifyCharacteristic, notify],
    [WAND_PROTOCOL.writeCharacteristic, writer],
  ]));
  const batteryService = new MockService(new Map([[WAND_PROTOCOL.batteryLevel, battery]]));
  const server = {
    async getPrimaryService(uuid) {
      if (uuid === WAND_PROTOCOL.service) return wandService;
      if (!missingBattery && uuid === WAND_PROTOCOL.batteryService) return batteryService;
      throw new Error("Service not found");
    },
  };
  const device = new EventTarget();
  device.name = name;
  device.gatt = {
    async connect() { return server; },
    disconnect() { device.dispatchEvent(new Event("gattserverdisconnected")); },
  };
  const calls = [];
  const bluetooth = {
    async requestDevice(options) {
      calls.push(options);
      return device;
    },
  };
  const windowObject = new EventTarget();
  windowObject.top = windowObject;
  windowObject.location = { protocol: "https:", hostname: "example.test" };
  windowObject.isSecureContext = true;
  const documentObject = new EventTarget();
  documentObject.visibilityState = "visible";
  return { transport: new BrowserWandTransport({ bluetooth, windowObject, documentObject }), notify, writer, device, calls, windowObject, documentObject };
}

test("uses Wand Browser-supported prefix filters and only requested GATT services", () => {
  assert.deepEqual(WAND_REQUEST_OPTIONS, {
    filters: [{ namePrefix: "MCW-" }],
    optionalServices: [WAND_PROTOCOL.service, WAND_PROTOCOL.batteryService],
  });
  const supported = getBrowserBleAvailability({
    navigatorObject: { bluetooth: { requestDevice() {} } },
    windowObject: { top: null },
    locationObject: { protocol: "https:" },
    secureContext: true,
  });
  assert.equal(supported.available, false);
  assert.match(supported.reason, /directly/i);

  const unsupported = getBrowserBleAvailability({
    navigatorObject: {},
    windowObject: { top: null },
    locationObject: { protocol: "https:" },
    secureContext: true,
  });
  assert.equal(unsupported.available, false);
  assert.match(unsupported.reason, /Wand Browser/i);

  const topLevelWindow = {};
  topLevelWindow.top = topLevelWindow;
  const insecure = getBrowserBleAvailability({
    navigatorObject: { bluetooth: { requestDevice() {} } },
    windowObject: topLevelWindow,
    locationObject: { protocol: "http:", hostname: "example.test" },
    secureContext: false,
  });
  assert.equal(insecure.available, false);
  assert.match(insecure.reason, /HTTPS/i);
});

test("does not open a Bluetooth picker from an insecure page", async () => {
  const env = createEnvironment();
  env.windowObject.location = { protocol: "http:", hostname: "example.test" };
  env.windowObject.isSecureContext = false;
  await assert.rejects(env.transport.connect(), /secure HTTPS/i);
  assert.equal(env.calls.length, 0);
});

test("connects, reads battery, subscribes, decodes cast notifications, and replies only to keepalive", async () => {
  const env = createEnvironment();
  const states = [];
  const events = [];
  env.transport.onState = (state) => states.push(state);
  env.transport.onEvent = (event) => events.push(event);

  const result = await env.transport.connect();
  assert.deepEqual(result, { name: "MCW-TEST", battery: 82 });
  assert.equal(env.notify.started, true);
  assert.equal(env.calls.length, 1);
  assert.equal(env.calls[0].filters[0].namePrefix, "MCW-");

  const name = new TextEncoder().encode("Lumos");
  const spellPacket = new Uint8Array(4 + name.length);
  spellPacket[0] = 0x24;
  spellPacket[3] = name.length;
  spellPacket.set(name, 4);
  env.notify.notify(spellPacket);
  env.notify.notify(Uint8Array.of(0x01));

  assert.deepEqual(events.map(({ type, name: spell }) => [type, spell]), [
    ["spell", "Lumos"],
    ["keepalive", undefined],
  ]);
  await new Promise((resolve) => setImmediate(resolve));
  assert.deepEqual(env.writer.writes, [[0x01]]);
  assert.equal(states.at(-1).status, "connected");
});

test("requires an explicit reconnect after backgrounding or a GATT disconnect", async () => {
  const env = createEnvironment();
  const states = [];
  env.transport.onState = (state) => states.push(state);
  await env.transport.connect();
  env.documentObject.visibilityState = "hidden";
  env.documentObject.dispatchEvent(new Event("visibilitychange"));
  assert.equal(states.at(-1).status, "reconnect-required");
  assert.equal(env.transport.device, null);

  env.documentObject.visibilityState = "visible";
  await env.transport.connect();
  env.device.dispatchEvent(new Event("gattserverdisconnected"));
  assert.equal(states.at(-1).status, "reconnect-required");
  assert.equal(env.calls.length, 2);
  await env.transport.connect();
  assert.equal(env.calls.length, 3);
});

test("rejects boxes and does not silently accept a missing wand name", async () => {
  const env = createEnvironment({ name: "MCB-123" });
  await assert.rejects(env.transport.connect(), /not named MCW-/);
  assert.equal(env.transport.status, "error");
});

test("demo transport is separate and explicitly marks simulated casts", async () => {
  const demo = new SimulatedWandTransport();
  const states = [];
  const events = [];
  demo.onState = (state) => states.push(state);
  demo.onEvent = (event) => events.push(event);
  await demo.connect();
  await demo.cast("Lumos");
  assert.equal(states.at(-1).simulated, true);
  assert.equal(events[0].simulated, true);
  assert.equal(events[0].name, "Lumos");
  await demo.disconnect();
  assert.equal(states.at(-1).status, "disconnected");
  await demo.reconnect();
  assert.equal(states.at(-1).status, "connected");
});
