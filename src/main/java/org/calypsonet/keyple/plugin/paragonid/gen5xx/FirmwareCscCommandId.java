/* **************************************************************************************
 * Copyright (c) 2023 SNCF https://www.sncf.com/
 *
 * All rights reserved. This program and the accompanying materials
 * are made available solely under the terms of a private license.
 * Unauthorized copying of this file, via any medium, is strictly prohibited.
 * Proprietary and confidential.
 ************************************************************************************** */
package org.calypsonet.keyple.plugin.paragonid.gen5xx;

/**
 * Enum representing firmware commands identifiers from the Paragon ID CSC API.
 *
 * <p>Each command is associated with a specific class byte and instruction byte.
 *
 * @since 1.0.0
 */
enum FirmwareCscCommandId {
  WRITE_CONFIG_EEPROM((byte) 0x00, (byte) 0x07),
  READ_CONFIG_EEPROM((byte) 0x00, (byte) 0x08),
  SOFTWARE_VERSION((byte) 0x01, (byte) 0x01),
  RESET_SAM((byte) 0x01, (byte) 0x13),
  SEND_TO_SAM((byte) 0x01, (byte) 0x14),
  SET_SAM_BAUDRATE_PPS((byte) 0x01, (byte) 0x27),
  READ_VASUP_VALUE((byte) 0x01, (byte) 0x50),
  WRITE_VASUP_VALUE((byte) 0x01, (byte) 0x51),
  READ_ECP_PROPERTIES((byte) 0x01, (byte) 0x52),
  WRITE_ECP_PROPERTIES((byte) 0x01, (byte) 0x53);

  /**
   * The class byte of the firmware command.
   *
   * @since 1.0.0
   */
  private final byte classByte;

  /**
   * The instruction byte of the firmware command.
   *
   * @since 1.0.0
   */
  private final byte instructionByte;

  /**
   * Constructs a new FirmwareCscCommandId with the specified class and instruction bytes.
   *
   * @param classByte The class byte of the command.
   * @param instructionByte The instruction byte of the command.
   * @since 1.0.0
   */
  FirmwareCscCommandId(byte classByte, byte instructionByte) {
    this.classByte = classByte;
    this.instructionByte = instructionByte;
  }

  /**
   * Retrieves the class byte of the command.
   *
   * @return The class byte.
   * @since 1.0.0
   */
  byte getClassByte() {
    return classByte;
  }

  /**
   * Retrieves the instruction byte of the command.
   *
   * @return The instruction byte.
   * @since 1.0.0
   */
  byte getInstructionByte() {
    return instructionByte;
  }
}
