/* **************************************************************************************
 * Copyright (c) 2026 Calypso Networks Association https://www.calypsonet.org/
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * See the NOTICE file(s) distributed with this work for additional information
 * regarding copyright ownership.
 *
 * This program and the accompanying materials are made available under the terms of the
 * Eclipse Public License 2.0 which is available at http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 ************************************************************************************** */
package org.calypsonet.keyple.plugin.paragonid.gen5xx;

/**
 * Represents a firmware command.
 *
 * @since 1.0.0
 */
class FirmwareCommand {

  private final byte[] commandBytes;

  /**
   * Constructs a new firmware command with the specified command identifier and payload.
   *
   * @param firmwareCscCommandId The command identifier.
   * @param payload The byte array payload for the command.
   * @since 1.0.0
   */
  FirmwareCommand(FirmwareCscCommandId firmwareCscCommandId, byte[] payload) {
    // Command byte array initialization
    // First byte is 0, the second is class byte, the third is instruction byte, followed by the
    // payload
    commandBytes = new byte[3 + payload.length];
    commandBytes[0] = 0; // protocol byte
    commandBytes[1] = firmwareCscCommandId.getClassByte();
    commandBytes[2] = firmwareCscCommandId.getInstructionByte();
    System.arraycopy(payload, 0, commandBytes, 3, payload.length);
  }

  /**
   * Constructs a new firmware command with the specified command identifier and no payload.
   *
   * @param firmwareCscCommandId The command identifier.
   * @since 1.0.0
   */
  FirmwareCommand(FirmwareCscCommandId firmwareCscCommandId) {
    this(firmwareCscCommandId, new byte[0]);
  }

  /**
   * Constructs a new firmware command with the specified command identifier, payload, SAM slot
   * number, and direction.
   *
   * <p>This constructor is dedicated to SAM commands.
   *
   * @param firmwareCscCommandId The command identifier.
   * @param payload The byte array payload for the command.
   * @param slotNumber The SAM slot number.
   * @param direction The direction byte.
   * @since 1.0.0
   */
  FirmwareCommand(
      FirmwareCscCommandId firmwareCscCommandId, byte[] payload, byte slotNumber, byte direction) {
    // Command byte array initialization
    // First byte is 0, second is class byte, third is instruction byte, fourth is slot number,
    // fifth is the length of payload + 1, followed by the payload, and finally the direction
    commandBytes = new byte[6 + payload.length]; // 6 initial bytes + payload length
    commandBytes[0] = 0; // protocol byte
    commandBytes[1] = firmwareCscCommandId.getClassByte();
    commandBytes[2] = firmwareCscCommandId.getInstructionByte();
    commandBytes[3] = slotNumber;
    commandBytes[4] = (byte) (payload.length + 1); // payload length + 1
    System.arraycopy(
        payload, 0, commandBytes, 5, payload.length); // copy payload starting at index 5
    commandBytes[5 + payload.length] = direction; // direction is the last byte
  }

  /**
   * Retrieves the command bytes of this firmware command.
   *
   * @return The byte array to be sent to the device.
   * @since 1.0.0
   */
  byte[] getCommandBytes() {
    return commandBytes.clone();
  }
}
