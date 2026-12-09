import test from "node:test";
import assert from "node:assert/strict";
import { decodeWandNotification, isWandName } from "../src/wand-protocol.js";

test("decodes the Android spell notification format", () => {
  const bytes = new TextEncoder().encode("Lumos");
  const packet = new Uint8Array(4 + bytes.length);
  packet[0] = 0x24;
  packet[3] = bytes.length;
  packet.set(bytes, 4);
  assert.deepEqual(decodeWandNotification(packet), { type: "spell", name: "Lumos" });
});

test("decodes touch masks and keepalive without inventing commands", () => {
  assert.deepEqual(decodeWandNotification(Uint8Array.of(0x10, 0xff)), { type: "touch", mask: 0x0f });
  assert.deepEqual(decodeWandNotification(Uint8Array.of(0x01)), { type: "keepalive" });
});

test("decodes little-endian motion samples as signed values", () => {
  const packet = Uint8Array.of(
    0x2c, 0x34, 0x12, 1,
    0xff, 0xff, 0x02, 0x00, 0x00, 0x80, 0x34, 0x12, 0xff, 0x7f, 0x00, 0x00,
  );
  assert.deepEqual(decodeWandNotification(packet), {
    type: "motion",
    sequence: 0x1234,
    samples: [{ gx: -1, gy: 2, gz: -32768, ax: 0x1234, ay: 32767, az: 0 }],
  });
});

test("rejects malformed packets and preserves unknown opcodes", () => {
  assert.deepEqual(decodeWandNotification(new Uint8Array()), { type: "malformed" });
  assert.deepEqual(decodeWandNotification(Uint8Array.of(0x10)), { type: "malformed" });
  assert.deepEqual(decodeWandNotification(Uint8Array.of(0x24, 0, 0, 3, 65)), { type: "malformed" });
  assert.deepEqual(decodeWandNotification(Uint8Array.of(0x2c, 1, 0, 1, 0)), { type: "malformed" });
  assert.deepEqual(decodeWandNotification(Uint8Array.of(0x77, 0)), { type: "unknown", opcode: 0x77 });
});

test("classifies only the wand prefix for the browser adapter", () => {
  assert.equal(isWandName("MCW-123"), true);
  assert.equal(isWandName("mcw-123"), true);
  assert.equal(isWandName("MCB-123"), false);
  assert.equal(isWandName("other"), false);
});
