import { decodeWandNotification, isWandName, WAND_PROTOCOL } from "./wand-protocol.js";

const REQUEST_OPTIONS = Object.freeze({
  filters: [{ namePrefix: "MCW-" }],
  optionalServices: [WAND_PROTOCOL.service, WAND_PROTOCOL.batteryService],
});

function canAccessTopLevel(windowObject) {
  if (!windowObject) return false;
  try {
    return windowObject.top === windowObject;
  } catch {
    return false;
  }
}

export function getBrowserBleAvailability({
  navigatorObject = globalThis.navigator,
  windowObject = globalThis.window,
  locationObject = globalThis.location,
  secureContext = globalThis.isSecureContext,
} = {}) {
  const topLevel = canAccessTopLevel(windowObject);
  const secure = secureContext === true
    || locationObject?.protocol === "https:"
    || locationObject?.hostname === "localhost";
  const bluetooth = navigatorObject?.bluetooth;
  const apiAvailable = Boolean(bluetooth && typeof bluetooth.requestDevice === "function");

  let reason = "";
  if (!topLevel) reason = "Open this page directly in Wand Browser; embedded previews cannot access the wand.";
  else if (!secure) reason = "Bluetooth requires a secure HTTPS page. Open the private published link.";
  else if (!apiAvailable) reason = "Open this page directly in Wand Browser on iPhone to connect a wand.";
  return { available: topLevel && secure && apiAvailable, topLevel, secure, apiAvailable, reason };
}

export class BrowserWandTransport {
  constructor({
    bluetooth = globalThis.navigator?.bluetooth,
    windowObject = globalThis.window,
    documentObject = globalThis.document,
  } = {}) {
    this.bluetooth = bluetooth;
    this.windowObject = windowObject;
    this.documentObject = documentObject;
    this.device = null;
    this.server = null;
    this.notifyCharacteristic = null;
    this.writeCharacteristic = null;
    this.battery = null;
    this.status = "disconnected";
    this.onState = () => {};
    this.onEvent = () => {};
    this._notificationHandler = (event) => this._receive(event);
    this._disconnectHandler = () => this._resetHandles("reconnect-required", "Wand disconnected. Tap reconnect to choose it again.");
    this._visibilityHandler = () => {
      if (this.documentObject?.visibilityState === "hidden") {
        this._requireReconnect("Wand Browser paused the Bluetooth session. Return here and tap reconnect.");
      }
    };
    this._pageHideHandler = () => {
      this._requireReconnect("This page was reloaded or left. Tap reconnect when it is open again.");
    };
    this.documentObject?.addEventListener?.("visibilitychange", this._visibilityHandler);
    this.windowObject?.addEventListener?.("pagehide", this._pageHideHandler);
  }

  setState(status, message = "", extra = {}) {
    this.status = status;
    this.onState({ status, message, name: this.device?.name ?? "", battery: this.battery, ...extra });
  }

  async connect() {
    const availability = getBrowserBleAvailability({
      navigatorObject: { bluetooth: this.bluetooth },
      windowObject: this.windowObject,
      locationObject: this.windowObject?.location ?? globalThis.location,
      secureContext: this.windowObject?.isSecureContext ?? globalThis.isSecureContext,
    });
    if (!availability.available) {
      this.setState("unsupported", availability.reason);
      throw new Error(availability.reason);
    }
    if (this.documentObject?.visibilityState === "hidden") {
      throw new Error("Bring Wand Browser to the foreground, then tap connect.");
    }

    this.disconnect({ notify: false });
    this.setState("requesting", "Choose an MCW wand in the Bluetooth picker.");
    try {
      // Wand Browser supports name and namePrefix filters and explicit optionalServices.
      const device = await this.bluetooth.requestDevice(REQUEST_OPTIONS);
      if (!isWandName(device?.name)) {
        throw new Error("That device is not named MCW- and was not connected.");
      }
      if (!device.gatt) throw new Error("The selected device does not expose GATT.");

      this.device = device;
      this.device.addEventListener("gattserverdisconnected", this._disconnectHandler);
      this.setState("connecting", `Connecting to ${device.name}…`);
      this.server = await device.gatt.connect();

      const service = await this.server.getPrimaryService(WAND_PROTOCOL.service);
      const writer = await service.getCharacteristic(WAND_PROTOCOL.writeCharacteristic);
      if (!writer.properties?.writeWithoutResponse) {
        throw new Error("The wand command characteristic does not support the Android app's write mode.");
      }
      const notifier = await service.getCharacteristic(WAND_PROTOCOL.notifyCharacteristic);
      if (!notifier.properties?.notify) {
        throw new Error("The wand does not expose the expected notification characteristic.");
      }
      this.writeCharacteristic = writer;
      this.notifyCharacteristic = notifier;

      await this._readBattery(this.server);
      notifier.addEventListener("characteristicvaluechanged", this._notificationHandler);
      await notifier.startNotifications();
      this.setState("connected", "Live wand notifications are on.", { name: device.name });
      return { name: device.name, battery: this.battery };
    } catch (error) {
      this._detachCharacteristics();
      try { this.device?.gatt?.disconnect(); } catch {}
      this._resetHandles("error", error?.message || "Wand connection failed.");
      throw error;
    }
  }

  async _readBattery(server) {
    this.battery = null;
    try {
      const batteryService = await server.getPrimaryService(WAND_PROTOCOL.batteryService);
      const batteryCharacteristic = await batteryService.getCharacteristic(WAND_PROTOCOL.batteryLevel);
      const value = await batteryCharacteristic.readValue();
      const level = value.getUint8(0);
      if (level <= 100) this.battery = level;
      this.onState({ status: "connecting", message: "Reading wand battery…", name: this.device?.name ?? "", battery: this.battery });
    } catch {
      // The Android transport treats the battery characteristic as optional.
    }
  }

  _receive(event) {
    const value = event?.target?.value;
    if (!value) {
      this.onEvent({ type: "malformed" });
      return;
    }
    const decoded = decodeWandNotification(value);
    this.onEvent(decoded);
    if (decoded.type === "keepalive") {
      // Exact one-byte response used by the current Android transport; no other
      // command is sent by the browser adapter.
      Promise.resolve()
        .then(() => this.writeCharacteristic?.writeValueWithoutResponse(new Uint8Array([0x01])))
        .catch((error) => this.setState("connected", `Wand keepalive reply failed: ${error.message}`));
    }
  }

  _detachCharacteristics() {
    this.notifyCharacteristic?.removeEventListener?.("characteristicvaluechanged", this._notificationHandler);
    this.device?.removeEventListener?.("gattserverdisconnected", this._disconnectHandler);
    this.notifyCharacteristic = null;
    this.writeCharacteristic = null;
  }

  _resetHandles(status, message) {
    this._detachCharacteristics();
    this.server = null;
    this.battery = null;
    this.device = null;
    this.setState(status, message);
  }

  _requireReconnect(message) {
    if (this.status !== "connected" && this.status !== "connecting") return;
    try { this.device?.gatt?.disconnect(); } catch {}
    this._resetHandles("reconnect-required", message);
  }

  disconnect({ notify = true } = {}) {
    const device = this.device;
    this._detachCharacteristics();
    this.server = null;
    this.device = null;
    this.battery = null;
    try { device?.gatt?.disconnect(); } catch {}
    if (notify) this.setState("disconnected", "Wand disconnected.");
  }

  destroy() {
    this.disconnect({ notify: false });
    this.documentObject?.removeEventListener?.("visibilitychange", this._visibilityHandler);
    this.windowObject?.removeEventListener?.("pagehide", this._pageHideHandler);
  }
}

export { REQUEST_OPTIONS as WAND_REQUEST_OPTIONS };
