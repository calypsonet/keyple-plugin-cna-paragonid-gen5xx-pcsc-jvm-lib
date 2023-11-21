/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

public enum FirmwareCscInstruction {
  SOFTWARE_VERSION((byte) 0x01),
  RESET_SAM((byte) 0x13),
  SEND_TO_SAM((byte) 0x14),
  SELECT_SAM((byte) 0x19),
  SET_SAM_BAUDRATE_PPS((byte) 0x27);

  private final byte instructionByte;

  FirmwareCscInstruction(byte instructionByte) {
    this.instructionByte = instructionByte;
  }

  public byte getInstructionByte() {
    return instructionByte;
  }
}
