/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package com.sncf.keyple.plugin.paragonid.gen5xx;

enum FirmwareCscCommandId {
  WRITE_CONFIG_EEPROM((byte) 0x00, (byte) 0x07),
  READ_CONFIG_EEPROM((byte) 0x00, (byte) 0x08),

  SOFTWARE_VERSION((byte) 0x01, (byte) 0x01),
  RESET_SAM((byte) 0x01, (byte) 0x13),
  SEND_TO_SAM((byte) 0x01, (byte) 0x14),
  SELECT_SAM((byte) 0x01, (byte) 0x19),
  SET_SAM_BAUDRATE_PPS((byte) 0x01, (byte) 0x27),
  READ_VASUP_VALUE((byte) 0x01, (byte) 0x50),
  WRITE_VASUP_VALUE((byte) 0x01, (byte) 0x51),
  READ_ECP_PROPERTIES((byte) 0x01, (byte) 0x52),
  WRITE_ECP_PROPERTIES((byte) 0x01, (byte) 0x53);

  private final byte classByte;
  private final byte instructionByte;

  FirmwareCscCommandId(byte classByte, byte instructionByte) {
    this.classByte = classByte;
    this.instructionByte = instructionByte;
  }

  byte getClassByte() {
    return classByte;
  }

  byte getInstructionByte() {
    return instructionByte;
  }
}
