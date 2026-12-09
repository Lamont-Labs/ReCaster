export const WAND_PROTOCOL = Object.freeze({
  service: "57420001-587e-48a0-974c-544d6163c577",
  writeCharacteristic: "57420002-587e-48a0-974c-544d6163c577",
  notifyCharacteristic: "57420003-587e-48a0-974c-544d6163c577",
  batteryService: "0000180f-0000-1000-8000-00805f9b34fb",
  batteryLevel: "00002a19-0000-1000-8000-00805f9b34fb",
});

function asBytes(value) {
  if (value instanceof Uint8Array) return value;
  if (value instanceof ArrayBuffer) return new Uint8Array(value);
  if (ArrayBuffer.isView(value)) {
    return new Uint8Array(value.buffer, value.byteOffset, value.byteLength);
  }
  throw new TypeError("Wand notifications must be an ArrayBuffer or byte view.");
}

function unsignedWord(bytes, offset) {
  return bytes[offset] | (bytes[offset + 1] << 8);
}

function signedWord(bytes, offset) {
  const word = unsignedWord(bytes, offset);
  return word & 0x8000 ? word - 0x10000 : word;
}

export function decodeWandNotification(value) {
  const bytes = asBytes(value);
  if (bytes.length === 0) return { type: "malformed" };

  const opcode = bytes[0];
  if (opcode === 0x01) return { type: "keepalive" };

  if (opcode === 0x10) {
    return bytes.length === 2
      ? { type: "touch", mask: bytes[1] & 0x0f }
      : { type: "malformed" };
  }

  if (opcode === 0x24) {
    const nameLength = bytes[3];
    if (bytes.length < 4 || !nameLength || bytes.length !== 4 + nameLength) {
      return { type: "malformed" };
    }
    return {
      type: "spell",
      name: new TextDecoder("utf-8").decode(bytes.subarray(4)),
    };
  }

  if (opcode === 0x2c) {
    if (bytes.length < 4) return { type: "malformed" };
    const sampleCount = bytes[3];
    if (bytes.length !== 4 + 12 * sampleCount) {
      return { type: "malformed" };
    }
    const samples = [];
    for (let index = 0; index < sampleCount; index += 1) {
      const offset = 4 + index * 12;
      samples.push({
        gx: signedWord(bytes, offset),
        gy: signedWord(bytes, offset + 2),
        gz: signedWord(bytes, offset + 4),
        ax: signedWord(bytes, offset + 6),
        ay: signedWord(bytes, offset + 8),
        az: signedWord(bytes, offset + 10),
      });
    }
    return {
      type: "motion",
      sequence: unsignedWord(bytes, 1),
      samples,
    };
  }

  return { type: "unknown", opcode };
}

export function isWandName(name) {
  return typeof name === "string" && name.toUpperCase().startsWith("MCW-");
}
