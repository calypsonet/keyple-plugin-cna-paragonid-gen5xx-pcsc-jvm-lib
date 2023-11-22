/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

public class FirmwareCommand {
  private final byte[] commandBytes;

  public FirmwareCommand(FirmwareCscCommandId firmwareCscCommandId, byte[] payload) {
    // Command byte array initialization
    // First byte is 0, second is class byte, third is instruction byte, followed by the payload
    commandBytes = new byte[3 + payload.length];
    commandBytes[0] = 0; // protocol byte
    commandBytes[1] = firmwareCscCommandId.getClassByte();
    commandBytes[2] = firmwareCscCommandId.getInstructionByte();
    System.arraycopy(payload, 0, commandBytes, 3, payload.length);
  }

  public FirmwareCommand(FirmwareCscCommandId firmwareCscCommandId) {
    this(firmwareCscCommandId, new byte[0]);
  }

  public FirmwareCommand(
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

  public byte[] getCommandBytes() {
    return commandBytes;
  }
}
