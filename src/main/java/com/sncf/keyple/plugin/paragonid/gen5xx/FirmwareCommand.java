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

  public FirmwareCommand(FirmwareCscInstruction cscInstruction, byte[] payload) {
    // Command byte array initialization
    // First byte is 0, second is class byte, third is instruction byte, followed by the payload
    this.commandBytes = new byte[3 + payload.length];
    this.commandBytes[0] = 0; // protocol byte
    this.commandBytes[1] = 1; // system class
    this.commandBytes[2] = cscInstruction.getInstructionByte();
    System.arraycopy(payload, 0, this.commandBytes, 3, payload.length);
  }

  public FirmwareCommand(FirmwareCscInstruction cscInstruction) {
    this(cscInstruction, new byte[0]);
  }

  public byte[] getCommandBytes() {
    return commandBytes;
  }
}
